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
 * Para çekme yanıt DTO'si.
 * Transaction ID, account ID, miktar, yeni bakiye, status ve oluşturulma tarihi içerir.
 * DepositResponse kalıbına göre tasarlanmıştır.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WithdrawalResponse {

    private UUID transactionId;
    private UUID accountId;
    private BigDecimal amount;
    private BigDecimal newBalance;
    private TransactionStatus status;
    private LocalDateTime createdAt;
}