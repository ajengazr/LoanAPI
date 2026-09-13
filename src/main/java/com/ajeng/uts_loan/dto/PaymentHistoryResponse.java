package com.ajeng.uts_loan.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.ajeng.uts_loan.enums.PaymentMethod;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PaymentHistoryResponse {

    private Integer paymentId;

    private BigDecimal amount;

    private LocalDate paymentDate;

    private PaymentMethod paymentMethod;
}
