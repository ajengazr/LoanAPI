package com.ajeng.uts_loan.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.ajeng.uts_loan.enums.LoanStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Bentuk tunggal untuk seluruh respons pinjaman.
 *
 * <p>Menggantikan dua DTO terpisah pada versi sebelumnya, di mana daftar
 * pinjaman aktif membawa identitas nasabah sementara hasil pencarian tidak.
 * Kini setiap pinjaman selalu membawa konteks nasabahnya.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class LoanResponse {

    private Integer loanId;

    private Integer customerId;

    private String accountNumber;

    private String customerName;

    private BigDecimal amount;

    private BigDecimal remain;

    /** Diturunkan dari amount dikurangi remain, disajikan agar klien tidak menghitung sendiri. */
    private BigDecimal paidAmount;

    private LocalDate startDate;

    private LocalDate dueDate;

    private String tenor;

    private LoanStatus status;
}
