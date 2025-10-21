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
public class FindAllCustomerRequest {
    private String accountNumber;
    private String customerName;
    private String customerType;
    @NotNull
    private Integer page;
    @NotNull
    private Integer size;

}
