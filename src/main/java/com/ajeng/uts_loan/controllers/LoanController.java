package com.ajeng.uts_loan.controllers;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ajeng.uts_loan.dto.FindAllLoanRequest;
import com.ajeng.uts_loan.dto.LoanRequest;
import com.ajeng.uts_loan.dto.LoanResponse;
import com.ajeng.uts_loan.dto.PagingResponse;
import com.ajeng.uts_loan.dto.UpdateLoanRequest;
import com.ajeng.uts_loan.dto.WebResponse;
import com.ajeng.uts_loan.enums.LoanStatus;
import com.ajeng.uts_loan.services.LoanService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/api/v1/loans")
@Validated
@PreAuthorize("hasRole('OFFICER')")
public class LoanController {

    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WebResponse<LoanResponse> create(@RequestBody @Valid LoanRequest request) {
        return WebResponse.ok("Pinjaman berhasil ditambahkan", loanService.create(request));
    }

    /**
     * Pencarian pinjaman.
     *
     * <p>Daftar pinjaman aktif kini cukup dengan status=ACTIVE di sini, sehingga
     * endpoint terpisah untuk itu tidak diperlukan lagi.
     */
    @GetMapping
    public WebResponse<List<LoanResponse>> search(
            @RequestParam(required = false) Integer customerId,
            @RequestParam(required = false) LoanStatus status,
            @RequestParam(required = false) String tenor,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "page tidak boleh negatif") Integer page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "size minimal 1") @Max(value = 100, message = "size maksimal 100") Integer size) {

        Page<LoanResponse> result = loanService.findAllLoan(FindAllLoanRequest.builder()
                .customerId(customerId)
                .status(status)
                .tenor(tenor)
                .page(page)
                .size(size)
                .build());

        return WebResponse.ok("Data pinjaman berhasil dimuat", result.getContent(), PagingResponse.from(result));
    }

    @GetMapping("/{loanId}")
    public WebResponse<LoanResponse> findById(@PathVariable Integer loanId) {
        return WebResponse.ok("Data pinjaman berhasil dimuat", loanService.findById(loanId));
    }

    @PutMapping("/{loanId}")
    public WebResponse<LoanResponse> update(@PathVariable Integer loanId,
            @RequestBody @Valid UpdateLoanRequest request) {
        return WebResponse.ok("Data pinjaman berhasil diperbarui", loanService.update(loanId, request));
    }

    @DeleteMapping("/{loanId}")
    public WebResponse<String> delete(@PathVariable Integer loanId) {
        loanService.delete(loanId);
        return WebResponse.ok("Data pinjaman berhasil dihapus", "OK");
    }
}
