package com.ajeng.uts_loan.dto;

import java.math.BigDecimal;

import com.ajeng.uts_loan.enums.CustomerType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Ringkasan portofolio. Menyatukan dua endpoint laporan versi sebelumnya:
 * customerType bernilai null berarti seluruh nasabah.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PortfolioReportResponse {

    private CustomerType customerType;

    private BigDecimal totalPaid;

    private BigDecimal totalUnpaid;
}
