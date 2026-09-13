package com.ajeng.uts_loan.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.ajeng.uts_loan.enums.LoanStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class LoanHistoryResponse {

    private Integer loanId;

    private BigDecimal amount;

    private BigDecimal remain;

    private BigDecimal paidAmount;

    /** Sebelumnya salah ketik menjadi starDate dan ikut terbawa ke kontrak JSON. */
    private LocalDate startDate;

    private LocalDate dueDate;

    private String tenor;

    private LoanStatus status;

    private List<PaymentHistoryResponse> paymentHistory;
}
