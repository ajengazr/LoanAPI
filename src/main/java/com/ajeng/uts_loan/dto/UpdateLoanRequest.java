package com.ajeng.uts_loan.dto;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UpdateLoanRequest {
    @JsonIgnore
    private Integer loanId;
    private Integer amount;
    private LocalDate starDate;
    private String tenor;

}
