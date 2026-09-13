package com.ajeng.uts_loan.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.ajeng.uts_loan.enums.PaymentMethod;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PaymentRequest {

    @NotNull(message = "loanId wajib diisi")
    private Integer loanId;

    /**
     * Batas bawah inilah yang menutup jalur nominal negatif: sebelumnya
     * pembayaran bernilai minus lolos penjaga batas atas dan justru menaikkan
     * sisa pinjaman.
     */
    @NotNull(message = "amount wajib diisi")
    @DecimalMin(value = "0.01", message = "amount harus lebih besar dari nol")
    @Digits(integer = 17, fraction = 2, message = "amount maksimal 17 digit dengan 2 angka desimal")
    private BigDecimal amount;

    @NotNull(message = "paymentDate wajib diisi")
    @PastOrPresent(message = "paymentDate tidak boleh di masa depan")
    private LocalDate paymentDate;

    @NotNull(message = "paymentMethod wajib diisi (CREDIT_CARD, BANK_TRANSFER, atau E_WALLET)")
    private PaymentMethod paymentMethod;
}
