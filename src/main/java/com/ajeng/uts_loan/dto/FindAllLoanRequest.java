package com.ajeng.uts_loan.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class FindAllLoanRequest {
    
    private Integer customerId;

    private String status;
    private String tenor;

    @NotNull
    private Integer size;

    @NotNull
    private Integer page;


}
