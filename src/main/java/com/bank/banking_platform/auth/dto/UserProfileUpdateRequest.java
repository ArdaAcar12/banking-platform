package com.bank.banking_platform.auth.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * Kullanıcı profili güncelleme isteği.
 * Sadece isim ve soyisim güncellemesi izin verilir.
 * E-posta ve kullanıcı adı güncelleme yetkili değil (benzersizlik kısıtlaması).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileUpdateRequest {

    @Size(max = 100, message = "İsim en fazla 100 karakter olabilir.")
    private String firstName;

    @Size(max = 100, message = "Soyisim en fazla 100 karakter olabilir.")
    private String lastName;
}