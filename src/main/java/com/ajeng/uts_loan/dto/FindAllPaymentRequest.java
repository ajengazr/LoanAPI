package com.ajeng.uts_loan.dto;

import java.time.LocalDate;

import com.ajeng.uts_loan.enums.PaymentMethod;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Kriteria pencarian pembayaran. Field loadId sebelumnya salah ketik. */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class FindAllPaymentRequest {

    private Integer loanId;

    private LocalDate paymentDate;

    private PaymentMethod paymentMethod;

    private Integer page;

    private Integer size;
}
