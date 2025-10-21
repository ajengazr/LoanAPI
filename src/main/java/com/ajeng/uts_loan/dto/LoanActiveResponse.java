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
public class LoanActiveResponse {
    private Integer loanId;

    private Integer customerId;

    private String accountNumber;

    private String customerName; 

    private Integer amount;

    private Integer remain;

    private LocalDate startDate;

    private LocalDate dueDate;
    
    private String status;
}
