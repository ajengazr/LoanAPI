package com.ajeng.uts_loan.controllers;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ajeng.uts_loan.dto.FindAllPaymentRequest;
import com.ajeng.uts_loan.dto.PagingResponse;
import com.ajeng.uts_loan.dto.PaymentRequest;
import com.ajeng.uts_loan.dto.PaymentResponse;
import com.ajeng.uts_loan.dto.UpdatePaymentRequest;
import com.ajeng.uts_loan.dto.WebResponse;
import com.ajeng.uts_loan.services.PaymentService;

@RestController
public class PaymentController {
    
    @Autowired
    private PaymentService paymentService;

    @PostMapping("/payment")
    public WebResponse<PaymentResponse> create(@RequestBody PaymentRequest request) {
        PaymentResponse response = paymentService.create(request);
        return WebResponse.<PaymentResponse>builder().message("Data Berhasil Di Tambahkan").data(response).build();
    }

    @PutMapping("/payment/update/{paymentId}")
    public WebResponse<PaymentResponse> update(@RequestBody UpdatePaymentRequest request,
                                                @PathVariable("paymentId") Integer paymentId){

        request.setPaymentId(paymentId);
        PaymentResponse paymentResponse = paymentService.update(request);
        return WebResponse.<PaymentResponse>builder()
                            .data(paymentResponse)
                            .message("Data Berhasil Diupdate.")
                            .build();
    }

    @DeleteMapping("/payment/delete/{paymentId}")
    public WebResponse<String> delete(@PathVariable("paymentId") Integer paymentId){
        paymentService.delete(paymentId);;
        return WebResponse.<String>builder()
                            .data("OK")
                            .message("Data Berhasil Dihapus")
                            .build();
    }

    @GetMapping("/payment/search")
    public WebResponse<List<PaymentResponse>> search(
        @RequestParam(value = "loanId", required = false) Integer loanId,
        @RequestParam(value = "paymentDate", required = false) LocalDate paymentDate,
        @RequestParam(value = "paymentMethod", required = false) String paymentMethod,
        @RequestParam(value = "size", defaultValue = "10") Integer size,
        @RequestParam(value = "page", defaultValue = "0") Integer page){
         
            FindAllPaymentRequest request = FindAllPaymentRequest.builder()
                                                                    .loadId(loanId)
                                                                    .paymentDate(paymentDate)
                                                                    .paymentMethod(paymentMethod)
                                                                    .page(page)
                                                                    .size(size)
                                                                    .build();

            Page<PaymentResponse> paymentResponses = paymentService.findAllPayment(request);
            return WebResponse.<List<PaymentResponse>>builder()
                                .success(true)
                                .message("Data Berhasil Dimuat")
                                .data(paymentResponses.getContent())
                                .paging(PagingResponse.builder()
                                                        .currentPage(paymentResponses.getNumber())
                                                        .totalPage(paymentResponses.getTotalPages())
                                                        .size(paymentResponses.getSize())
                                                        .build())
                                .build();
    }
}
