package com.ajeng.uts_loan.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UpdatePaymentRequest {
    @NotNull
    private Integer paymentId;
    private Integer amount;
    private LocalDate paymenDate;
    private String paymentMethod;
    
}
