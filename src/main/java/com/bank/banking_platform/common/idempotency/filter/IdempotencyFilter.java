package com.bank.banking_platform.common.idempotency.filter;

import com.bank.banking_platform.auth.dto.ApiError;
import com.bank.banking_platform.common.idempotency.service.IdempotencyService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.Arrays;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * İstemek kimliği (idempotency key) filtresi.
 * Aşağıdaki state-changing endpoint'leri korur:
 *   POST /api/v1/accounts/deposit
 *   POST /api/v1/accounts/withdraw
 *   POST /api/v1/transactions/transfer
 *
 * İstek başlığında "Idempotency-Key" varsa ve daha önce kullanılmışsa 409 Conflict döner.
 * Key yoksa işleme devam edilir ve key 5 dakika boyunca saklanır.
 */
public class IdempotencyFilter extends OncePerRequestFilter {

    private static final String[] IDEMPOTENT_ENDPOINTS = {
        "/api/v1/accounts/deposit",
        "/api/v1/accounts/withdraw",
        "/api/v1/transactions/transfer"
    };

    private static final Duration DEFAULT_TTL = Duration.ofMinutes(5);

    private final IdempotencyService idempotencyService;
    private final ObjectMapper objectMapper;

    public IdempotencyFilter(IdempotencyService idempotencyService, ObjectMapper objectMapper) {
        this.idempotencyService = idempotencyService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String requestURI = request.getRequestURI();
        String method = request.getMethod();

        // Sadece state-changing metodlar ve tanımlı endpointler için kontrol et
        boolean isIdempotentEndpoint = Arrays.stream(IDEMPOTENT_ENDPOINTS)
            .anyMatch(requestURI::startsWith);

        if (isIdempotentEndpoint && ("POST".equalsIgnoreCase(method) ||
            "PUT".equalsIgnoreCase(method) || "DELETE".equalsIgnoreCase(method))) {

            String key = request.getHeader("Idempotency-Key");

            if (key != null && !key.isBlank()) {
                if (idempotencyService.isDuplicate(key)) {
                    // Duplicate istek: 409 Conflict döndür
                    response.setStatus(HttpServletResponse.SC_CONFLICT);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    ApiError error = ApiError.builder()
                        .timestamp(java.time.Instant.now())
                        .status(HttpServletResponse.SC_CONFLICT)
                        .error("Conflict")
                        .message("Bu istek zaten işlenmiştir. Aynı Idempotency-Key ile tekrar denemeyin.")
                        .path(requestURI)
                        .build();
                    objectMapper.writeValue(response.getWriter(), error);
                    return;
                }

                // Yeni istek: key'i erken kaydet (5 dakika TTL)
                idempotencyService.storeKey(key, DEFAULT_TTL);
            }
        }

        filterChain.doFilter(request, response);
    }
}
