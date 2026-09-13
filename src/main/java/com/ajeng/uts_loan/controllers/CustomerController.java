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

import com.ajeng.uts_loan.dto.CustomerRequest;
import com.ajeng.uts_loan.dto.CustomerResponse;
import com.ajeng.uts_loan.dto.FindAllCustomerRequest;
import com.ajeng.uts_loan.dto.LoanHistoryResponse;
import com.ajeng.uts_loan.dto.PagingResponse;
import com.ajeng.uts_loan.dto.WebResponse;
import com.ajeng.uts_loan.enums.CustomerType;
import com.ajeng.uts_loan.services.CustomerService;
import com.ajeng.uts_loan.services.LoanService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * Pengelolaan nasabah. Seluruhnya kewenangan petugas.
 *
 * <p>Anotasi Validated di tingkat kelas membuat batasan pada parameter kueri
 * benar-benar berlaku; sebelumnya batasan serupa ditulis pada DTO yang tidak
 * pernah dilewatkan ke validator, sehingga page negatif menembus menjadi 500.
 */
@RestController
@RequestMapping("/api/v1/customers")
@Validated
@PreAuthorize("hasRole('OFFICER')")
public class CustomerController {

    private final CustomerService customerService;
    private final LoanService loanService;

    public CustomerController(CustomerService customerService, LoanService loanService) {
        this.customerService = customerService;
        this.loanService = loanService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WebResponse<CustomerResponse> create(@RequestBody @Valid CustomerRequest request) {
        return WebResponse.ok("Data nasabah berhasil ditambahkan", customerService.create(request));
    }

    @GetMapping
    public WebResponse<List<CustomerResponse>> search(
            @RequestParam(required = false) String accountNumber,
            @RequestParam(required = false) String customerName,
            @RequestParam(required = false) CustomerType customerType,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "page tidak boleh negatif") Integer page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "size minimal 1") @Max(value = 100, message = "size maksimal 100") Integer size) {

        Page<CustomerResponse> result = customerService.findAllCustomer(FindAllCustomerRequest.builder()
                .accountNumber(accountNumber)
                .customerName(customerName)
                .customerType(customerType)
                .page(page)
                .size(size)
                .build());

        return WebResponse.ok("Data nasabah berhasil dimuat", result.getContent(), PagingResponse.from(result));
    }

    @GetMapping("/{customerId}")
    public WebResponse<CustomerResponse> findById(@PathVariable Integer customerId) {
        return WebResponse.ok("Data nasabah berhasil dimuat", customerService.findById(customerId));
    }

    @PutMapping("/{customerId}")
    public WebResponse<CustomerResponse> update(@PathVariable Integer customerId,
            @RequestBody @Valid CustomerRequest request) {
        return WebResponse.ok("Data nasabah berhasil diperbarui", customerService.update(customerId, request));
    }

    @DeleteMapping("/{customerId}")
    public WebResponse<String> delete(@PathVariable Integer customerId) {
        customerService.delete(customerId);
        return WebResponse.ok("Data nasabah berhasil dihapus", "OK");
    }

    /** Riwayat pinjaman seorang nasabah, dibaca petugas. Padanan nasabah ada di /api/v1/me/loans. */
    @GetMapping("/{customerId}/loans")
    public WebResponse<List<LoanHistoryResponse>> loanHistory(@PathVariable Integer customerId) {
        return WebResponse.ok("Riwayat pinjaman berhasil dimuat", loanService.loanHistory(customerId));
    }
}
