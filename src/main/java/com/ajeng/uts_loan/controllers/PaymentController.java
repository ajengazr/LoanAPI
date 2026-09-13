package com.ajeng.uts_loan.controllers;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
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

import com.ajeng.uts_loan.dto.FindAllPaymentRequest;
import com.ajeng.uts_loan.dto.PagingResponse;
import com.ajeng.uts_loan.dto.PaymentRequest;
import com.ajeng.uts_loan.dto.PaymentResponse;
import com.ajeng.uts_loan.dto.UpdatePaymentRequest;
import com.ajeng.uts_loan.dto.WebResponse;
import com.ajeng.uts_loan.enums.PaymentMethod;
import com.ajeng.uts_loan.services.PaymentService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/api/v1/payments")
@Validated
@PreAuthorize("hasRole('OFFICER')")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WebResponse<PaymentResponse> create(@RequestBody @Valid PaymentRequest request) {
        return WebResponse.ok("Pembayaran berhasil dicatat", paymentService.create(request));
    }

    @GetMapping
    public WebResponse<List<PaymentResponse>> search(
            @RequestParam(required = false) Integer loanId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate paymentDate,
            @RequestParam(required = false) PaymentMethod paymentMethod,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "page tidak boleh negatif") Integer page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "size minimal 1") @Max(value = 100, message = "size maksimal 100") Integer size) {

        Page<PaymentResponse> result = paymentService.findAllPayment(FindAllPaymentRequest.builder()
                .loanId(loanId)
                .paymentDate(paymentDate)
                .paymentMethod(paymentMethod)
                .page(page)
                .size(size)
                .build());

        return WebResponse.ok("Data pembayaran berhasil dimuat", result.getContent(), PagingResponse.from(result));
    }

    @GetMapping("/{paymentId}")
    public WebResponse<PaymentResponse> findById(@PathVariable Integer paymentId) {
        return WebResponse.ok("Data pembayaran berhasil dimuat", paymentService.findById(paymentId));
    }

    @PutMapping("/{paymentId}")
    public WebResponse<PaymentResponse> update(@PathVariable Integer paymentId,
            @RequestBody @Valid UpdatePaymentRequest request) {
        return WebResponse.ok("Pembayaran berhasil dikoreksi", paymentService.update(paymentId, request));
    }

    /** Pembatalan pembayaran. Nominalnya dikembalikan ke sisa pinjaman. */
    @DeleteMapping("/{paymentId}")
    public WebResponse<String> delete(@PathVariable Integer paymentId) {
        paymentService.delete(paymentId);
        return WebResponse.ok("Pembayaran berhasil dibatalkan", "OK");
    }
}
