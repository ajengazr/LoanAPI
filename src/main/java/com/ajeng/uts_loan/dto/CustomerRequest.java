package com.ajeng.uts_loan.dto;

import com.ajeng.uts_loan.enums.CustomerType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Dipakai untuk membuat maupun menyunting nasabah.
 *
 * <p>Satu DTO untuk dua operasi: id tidak pernah menjadi bagian dari badan
 * permintaan, melainkan diambil dari path. Ini menghapus kebutuhan akan field
 * ber-anotasi JsonIgnore yang harus diisi manual oleh controller.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CustomerRequest {

    @NotBlank(message = "accountNumber wajib diisi")
    @Pattern(regexp = "^[0-9]{8}$", message = "accountNumber harus tepat 8 digit angka")
    private String accountNumber;

    @NotBlank(message = "customerName wajib diisi")
    @Size(max = 150, message = "customerName maksimal 150 karakter")
    private String customerName;

    @Pattern(regexp = "^$|^[0-9+()\\-\\s]{6,25}$", message = "phone tidak valid")
    private String phone;

    @Size(max = 255, message = "address maksimal 255 karakter")
    private String address;

    @NotNull(message = "customerType wajib diisi (BASIC atau PRIORITY)")
    private CustomerType customerType;
}
