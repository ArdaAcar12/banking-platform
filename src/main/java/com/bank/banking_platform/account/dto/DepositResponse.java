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
 * Yatırma işlem yanıt DTO'sı.
 * Transaction ID, account ID, miktar, yeni bakiye, status ve oluşturulma tarihi içerir.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DepositResponse {

    private UUID transactionId;
    private UUID accountId;
    private BigDecimal amount;
    private BigDecimal newBalance;
    private TransactionStatus status;
    private LocalDateTime createdAt;
}