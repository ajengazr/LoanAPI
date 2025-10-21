package com.ajeng.uts_loan.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UpdateCustomerRequest {
    @JsonIgnore
    @NotNull
    private Integer id;

    @NotBlank
    @Size(min = 8, max = 8)
    private String accountNumber;
    private String customerName;
    private String phone;
    private String address;
    @NotBlank
    private String customerType;


}
