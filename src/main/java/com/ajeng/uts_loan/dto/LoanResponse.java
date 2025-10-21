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
public class LoanResponse {
    private Integer loanId;

    private Integer customerId;

    private Integer amount;

    private Integer remain;

    private LocalDate startDate;

    private LocalDate dueDate;
    
    private String tenor; 
    
    private String status;

}
