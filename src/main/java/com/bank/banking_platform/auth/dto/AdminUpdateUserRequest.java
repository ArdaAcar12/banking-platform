package com.bank.banking_platform.auth.dto;

import com.bank.banking_platform.auth.entity.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Admin tarafından kullanıcı güncelleme isteği.
 * Rol ve hesap durumu (kilitli/aktif) değiştirilebilir.
 */
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Data
public class AdminUpdateUserRequest {

    @NotNull(message = "Rol zorunludur.")
    private Role role;

    @NotBlank(message = "E-posta zorunludur.")
    private String email;

    @NotBlank(message = "Kullanıcı adı zorunludur.")
    private String username;

    @NotBlank(message = "Ad zorunludur.")
    private String firstName;

    @NotBlank(message = "Soyad zorunludur.")
    private String lastName;

    private Boolean enabled;

    private Boolean accountNonLocked;
}
