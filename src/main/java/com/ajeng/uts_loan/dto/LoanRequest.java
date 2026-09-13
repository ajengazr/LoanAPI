package com.ajeng.uts_loan.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class LoanRequest {

    @NotNull(message = "customerId wajib diisi")
    private Integer customerId;

    @NotNull(message = "amount wajib diisi")
    @DecimalMin(value = "0.01", message = "amount harus lebih besar dari nol")
    @Digits(integer = 17, fraction = 2, message = "amount maksimal 17 digit dengan 2 angka desimal")
    private BigDecimal amount;

    @NotNull(message = "startDate wajib diisi")
    private LocalDate startDate;

    /**
     * Tenor ditulis sebagai angka diikuti satuan, misalnya "6 bulan".
     *
     * <p>Pola ini dipaksa di batas masuk supaya pengurai tenor tidak pernah lagi
     * menerima teks yang membuatnya melempar NumberFormatException menjadi 500.
     */
    @NotNull(message = "tenor wajib diisi")
    @Pattern(regexp = "^\\s*([1-9][0-9]{0,2})\\s+(hari|minggu|bulan|tahun)\\s*$",
            flags = Pattern.Flag.CASE_INSENSITIVE,
            message = "tenor harus berupa angka 1-999 diikuti satuan hari, minggu, bulan, atau tahun. Contoh: 6 bulan")
    private String tenor;
}
