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
public class FindAllPaymentRequest {
    private Integer loadId;
    private LocalDate paymentDate;
    private String paymentMethod;
    
    @NotNull
    private Integer page;

    @NotNull
    private Integer size;


}
