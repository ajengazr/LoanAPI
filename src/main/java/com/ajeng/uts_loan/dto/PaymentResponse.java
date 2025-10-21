package com.ajeng.uts_loan.dto;

import java.time.LocalDate;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PaymentResponse {
    private Integer paymentId;
    private Integer amount;
    private LocalDate paymentDate;
    private String paymentMethod;
    private Integer loanId;
    private String message;

}
