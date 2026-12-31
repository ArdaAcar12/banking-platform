package com.bank.banking_platform.account.dto;

import java.math.BigDecimal;
import java.util.UUID;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Para transferi isteği DTO'su.
 * Kaynak hesap ID'si (fromAccountId) ve hedef hesap ID'si (toAccountId), miktar ve açıklama bilgilerini içerir.
 */
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Data
public class TransferRequest {

    @NotNull(message = "Kaynak hesap ID'si zorunludur.")
    private UUID fromAccountId;

    @NotNull(message = "Hedef hesap ID'si zorunludur.")
    private UUID toAccountId;

    @NotNull(message = "Miktar zorunludur.")
    @DecimalMin(value = "0.01", message = "Miktar 0.01'den büyük olmalıdır.")
    @DecimalMax(value = "999999999.99", message = "Miktar maksimum sınırı aşmıştır.")
    private BigDecimal amount;

    private String description;
}
