package com.ajeng.uts_loan.controllers;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ajeng.uts_loan.dto.PortfolioReportResponse;
import com.ajeng.uts_loan.dto.WebResponse;
import com.ajeng.uts_loan.enums.CustomerType;
import com.ajeng.uts_loan.services.LoanService;

/**
 * Laporan portofolio.
 *
 * <p>Menggantikan dua endpoint terpisah pada versi sebelumnya. Menyaring
 * berdasarkan jenis nasabah kini cukup dengan parameter kueri, dan tanpa
 * parameter itu laporannya mencakup seluruh nasabah.
 */
@RestController
@RequestMapping("/api/v1/reports")
@PreAuthorize("hasRole('OFFICER')")
public class ReportController {

    private final LoanService loanService;

    public ReportController(LoanService loanService) {
        this.loanService = loanService;
    }

    @GetMapping("/portfolio")
    public WebResponse<PortfolioReportResponse> portfolio(
            @RequestParam(required = false) CustomerType customerType) {
        return WebResponse.ok("Laporan portofolio berhasil dimuat", loanService.portfolioReport(customerType));
    }
}
