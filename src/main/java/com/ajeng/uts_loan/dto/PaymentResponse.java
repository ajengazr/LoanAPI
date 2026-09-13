package com.ajeng.uts_loan.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.ajeng.uts_loan.enums.LoanStatus;
import com.ajeng.uts_loan.enums.PaymentMethod;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Bukti pembayaran beserta keadaan pinjaman setelah pembayaran itu dibukukan.
 *
 * <p>Field message yang dulu menempel di sini sudah dihapus: keterangan bagi
 * manusia adalah urusan amplop WebResponse, bukan bagian dari data.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PaymentResponse {

    private Integer paymentId;

    private Integer loanId;

    private BigDecimal amount;

    private LocalDate paymentDate;

    private PaymentMethod paymentMethod;

    /** Sisa pinjaman setelah pembayaran ini diperhitungkan. */
    private BigDecimal loanRemain;

    private LoanStatus loanStatus;
}
