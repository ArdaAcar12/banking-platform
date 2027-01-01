package com.bank.banking_platform.account.dto;

import com.bank.banking_platform.account.entity.AccountStatus;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * Hesap durum güncelleme isteği.
 * Sadece status alanını güncelleme izni verilir.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountStatusUpdateRequest {

    private AccountStatus status;
}