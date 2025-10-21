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
public class LoanRequest {
    @NotNull
    private Integer customerId;
    private Integer amount;
    private LocalDate startDate;
    private String tenor;
}
