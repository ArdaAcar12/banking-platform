package com.bank.banking_platform.account.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Yatırma isteği DTO'sı.
 * Müşteriden alınan miktar ve açıklama bilgilerini içerir.
 */
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Data
public class DepositRequest {

    @NotNull(message = "Miktar zorunludur.")
    @DecimalMin(value = "0.01", message = "Miktar 0.01'den büyük olmalıdır.")
    @DecimalMax(value = "999999999.99", message = "Miktar maksimum sınırı aşmıştır.")
    private BigDecimal amount;

    private String description;
}