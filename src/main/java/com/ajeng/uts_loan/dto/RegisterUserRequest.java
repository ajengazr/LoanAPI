package com.ajeng.uts_loan.dto;

import com.ajeng.uts_loan.enums.Role;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Pembuatan akun. Hanya boleh dipanggil oleh OFFICER.
 *
 * <p>Tidak ada pendaftaran mandiri: pada sistem pembiayaan, akun nasabah
 * diterbitkan petugas setelah data nasabah terverifikasi, bukan oleh pengunjung
 * anonim. customerId wajib diisi bila peran yang diminta CUSTOMER.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RegisterUserRequest {

    @NotBlank(message = "username wajib diisi")
    @Size(min = 4, max = 60, message = "username harus 4 sampai 60 karakter")
    @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "username hanya boleh huruf, angka, titik, garis bawah, dan strip")
    private String username;

    @NotBlank(message = "password wajib diisi")
    @Size(min = 8, max = 72, message = "password harus 8 sampai 72 karakter")
    private String password;

    @NotNull(message = "role wajib diisi (OFFICER atau CUSTOMER)")
    private Role role;

    private Integer customerId;
}
