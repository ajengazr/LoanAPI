package com.ajeng.uts_loan.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CustomerRequest {

    @NotBlank(message = "accountNumber must not be blank")
    @Size(min = 8, max = 8, message = "accountNumber must be 8 characters long")
    private String accountNumber;

    private String customerName;

    private String phone;

    private String address;

    @NotBlank(message = "customerType must not be blank")
    private String customerType;

}
