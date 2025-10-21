package com.ajeng.uts_loan.dto;

import java.time.LocalDate;
import java.util.List;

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
    private Integer amount;
    private Integer remain;
    private LocalDate starDate;
    private LocalDate dueDate;
    private String tenor;
    private String status;
    private List<PaymentHistoryResponse> paymentHistory;
}
