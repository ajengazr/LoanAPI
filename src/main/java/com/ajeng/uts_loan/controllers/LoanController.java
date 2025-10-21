package com.ajeng.uts_loan.controllers;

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

import com.ajeng.uts_loan.dto.FindAllLoanRequest;
import com.ajeng.uts_loan.dto.LoanActiveResponse;
import com.ajeng.uts_loan.dto.LoanHistoryResponse;
import com.ajeng.uts_loan.dto.LoanRequest;
import com.ajeng.uts_loan.dto.LoanResponse;
import com.ajeng.uts_loan.dto.PagingResponse;
import com.ajeng.uts_loan.dto.PaidResponse;
import com.ajeng.uts_loan.dto.PaidResponseByCustomerType;
import com.ajeng.uts_loan.dto.UpdateLoanRequest;
import com.ajeng.uts_loan.dto.WebResponse;
import com.ajeng.uts_loan.services.LoanService;

@RestController
public class LoanController {
    @Autowired
    private LoanService loanService;

    @PostMapping("/loan")
    public WebResponse<LoanResponse> create(@RequestBody LoanRequest request){
        LoanResponse response = loanService.create(request);
        
        return WebResponse.<LoanResponse>builder()
                            .success(true)
                            .message("Data Berhasil Ditambahkan")
                            .data(response)
                            .build();
    }

    @GetMapping("/loan/search")
    public WebResponse<List<LoanResponse>> search(
        @RequestParam(value = "customerId", required = false) Integer customerId,
        @RequestParam(value = "tenor", required = false) String tenor,
        @RequestParam(value = "status", required = false) String status,
        @RequestParam(value = "size", defaultValue = "10") Integer size,
        @RequestParam(value = "page", defaultValue = "0") Integer page){

            FindAllLoanRequest request = FindAllLoanRequest.builder()
                                                            .customerId(customerId)
                                                            .tenor(tenor)
                                                            .status(status)
                                                            .page(page)
                                                            .size(size)
                                                            .build();
                                                        
            Page<LoanResponse> loanResponses =  loanService.findAllLoan(request);
            return WebResponse.<List<LoanResponse>>builder()
                                .success(true)
                                .message("Data Berhasil Dimuat")
                                .data(loanResponses.getContent())
                                .paging(PagingResponse.builder()
                                                        .currentPage(loanResponses.getNumber())
                                                        .totalPage(loanResponses.getTotalPages())
                                                        .size(loanResponses.getSize())
                                                        .build())
                                .build();
    }

    @PutMapping("loam/update/{loanId}")
    public WebResponse<LoanResponse> update(@RequestBody UpdateLoanRequest request,
                                            @PathVariable("loanId") Integer loanId){
                            
        request.setLoanId(loanId);
        LoanResponse loanResponse = loanService.update(request);
        return WebResponse.<LoanResponse>builder()
                            .success(true)
                            .message("Data Berhasil Diupdate")
                            .data(loanResponse)
                            .build();
    }

    @DeleteMapping("loan/delete/{loanId}")
    public WebResponse<String> delete (@PathVariable("loanId") Integer loanId){
        loanService.delete(loanId);
        return WebResponse.<String>builder()
                            .success(true)
                            .message("Data Berhasil Dihapus")
                            .data("OK")
                            .build();
    }

    @GetMapping("/loan-active")
    public WebResponse<List<LoanActiveResponse>> loanActive(){
        List<LoanActiveResponse> loanResponses = loanService.loanActive("active");
        return WebResponse.<List<LoanActiveResponse>>builder()
                            .success(true)
                            .message("Berhasil Memuat Data")
                            .data(loanResponses)
                            .build();
    }

    @GetMapping("/loan-report")
    public WebResponse<PaidResponse> loanRepost(){
        PaidResponse paidResponse = loanService.loanReport();
        return WebResponse.<PaidResponse>builder()
                            .success(true)
                            .message("Data Berhasil Dimuat")
                            .data(paidResponse)
                            .build();
    }

    @GetMapping("/loan-report-by-customer-type/{customerType}")
    public WebResponse<PaidResponseByCustomerType> loanReportCustomerType(@PathVariable("customerType") String customerType){
        PaidResponseByCustomerType paidResponseByCustomerType = loanService.loanReportByCustomerType(customerType);
        return WebResponse.<PaidResponseByCustomerType>builder()
                            .success(true)
                            .message("Data Berhasil Dimuat")
                            .data(paidResponseByCustomerType)
                            .build();
    }

    @GetMapping("/personal-loan-history/{accountNumber}")
    public WebResponse<List<LoanHistoryResponse>> getAllLoan(@PathVariable("accountNumber") String accountNumber){
        List<LoanHistoryResponse> loanResponses = loanService.getAllLoan(accountNumber);
        return WebResponse.<List<LoanHistoryResponse>>builder()
                            .success(true)
                            .message("Berhasil Memuat Data.")
                            .data(loanResponses)
                            .build();
    }

}
