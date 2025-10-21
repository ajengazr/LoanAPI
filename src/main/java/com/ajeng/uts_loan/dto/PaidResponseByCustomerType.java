package com.ajeng.uts_loan.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PaidResponseByCustomerType {
    private String customerType;
    private Integer totalPaid;
    private Integer totalUnpaid;

}
