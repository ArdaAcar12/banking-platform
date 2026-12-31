package com.bank.banking_platform.account.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import com.bank.banking_platform.transaction.entity.TransactionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Para transferi yanıt DTO'su.
 * Transaction ID, kaynak ve hedef account ID'leri, miktar, yeni bakiye, status ve oluşturulma tarihi içerir.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransferResponse {

    private UUID transactionId;
    private UUID fromAccountId;
    private UUID toAccountId;
    private BigDecimal amount;
    private BigDecimal newBalance;
    private TransactionStatus status;
    private LocalDateTime createdAt;
}
