package com.bank.banking_platform.transaction.controller;

import com.bank.banking_platform.account.dto.TransferRequest;
import com.bank.banking_platform.account.dto.TransferResponse;
import com.bank.banking_platform.auth.dto.ApiError;
import com.bank.banking_platform.auth.exception.AuthenticationException;
import com.bank.banking_platform.auth.security.CustomUserDetails;
import com.bank.banking_platform.transaction.dto.TransactionListResponse;
import com.bank.banking_platform.transaction.dto.TransactionResponse;
import com.bank.banking_platform.transaction.entity.TransactionStatus;
import com.bank.banking_platform.transaction.entity.TransactionType;
import com.bank.banking_platform.transaction.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/v1/transactions", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Transactions", description = "İşlem geçmişi işlemleri (listeleme, detay, filtreleme)")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(
        TransactionService transactionService
    ) {
        this.transactionService = transactionService;
    }

    @Operation(
        summary = "İşlem geçmişini listele",
        description = "Giriş yapmış kullanıcının kendi hesaplarına ait işlemleri sayfalı olarak döndürür."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "İşlem listesi",
            content = @Content(schema = @Schema(implementation = TransactionListResponse.class))),
        @ApiResponse(responseCode = "400", description = "Geçersiz istek parametreleri",
            content = @Content(schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "401", description = "Kimlik doğrulaması gerekli",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping
    public ResponseEntity<TransactionListResponse> listTransactions(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @RequestParam(required = false) TransactionType type,
        @RequestParam(required = false) TransactionStatus status,
        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
        @PageableDefault(page = 0, size = 20, sort = "createdAt,desc") Pageable pageable
    ) {
        UUID currentUserId = resolveCurrentUserId(userDetails);
        TransactionListResponse response = transactionService.listTransactions(
            currentUserId,
            pageable.getPageNumber(),
            pageable.getPageSize(),
            pageable.getSort().toString(),
            type,
            status,
            startDate,
            endDate
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/accounts/{accountId}/transactions")
    public ResponseEntity<TransactionListResponse> listTransactionsByAccount(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @PathVariable UUID accountId
    ) {
        UUID currentUserId = resolveCurrentUserId(userDetails);
        TransactionListResponse response = transactionService.listTransactionsByAccount(
            accountId, currentUserId, 0, 10, "createdAt,desc", null, null, null, null
        );
        return ResponseEntity.ok(response);
    }

    @Operation(
        summary = "İşlem detayı",
        description = "Belirtilen ID'ye sahip işlem detayını döndürür. Yalnızca işlem sahibi erişebilir."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "İşlem detayı",
            content = @Content(schema = @Schema(implementation = TransactionResponse.class))),
        @ApiResponse(responseCode = "401", description = "Kimlik doğrulaması gerekli",
            content = @Content(schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "403", description = "Yetkisiz erişim",
            content = @Content(schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "404", description = "İşlem bulunamadı",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<TransactionResponse> getTransaction(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @PathVariable UUID id
    ) {
        UUID currentUserId = resolveCurrentUserId(userDetails);
        TransactionResponse response = transactionService.getTransaction(currentUserId, id);
        return ResponseEntity.ok(response);
    }

    @Operation(
        summary = "Para transferi yap",
        description = "CUSTOMER kullanıcısı kendi hesabından başka bir hesaba para transferi yapar. " +
            "Double-entry ledger uygulanır (DEBIT kaynak, CREDIT hedef)."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Transfer başarılı",
            content = @Content(schema = @Schema(implementation = TransferResponse.class))),
        @ApiResponse(responseCode = "400", description = "Geçersiz miktar / yetersiz bakiye / aynı hesap / para birimi uyuşmazlığı",
            content = @Content(schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "403", description = "Yetersiz yetki - sadece CUSTOMER yapabilir",
            content = @Content(schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "404", description = "Kaynak veya hedef hesap bulunamadı",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('CUSTOMER')")
    @PostMapping("/transfer")
    public ResponseEntity<TransferResponse> transfer(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @Valid @RequestBody TransferRequest request
    ) {
        UUID currentUserId = resolveCurrentUserId(userDetails);
        TransferResponse response = transactionService.transfer(currentUserId, request.getFromAccountId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    private UUID resolveCurrentUserId(CustomUserDetails userDetails) {
        if (userDetails == null) {
            throw new AuthenticationException("Oturum bulunamadı.");
        }
        return userDetails.getId();
    }
}