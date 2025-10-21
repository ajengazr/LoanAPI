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

import com.ajeng.uts_loan.dto.CustomerRequest;
import com.ajeng.uts_loan.dto.CustomerResponse;
import com.ajeng.uts_loan.dto.FindAllCustomerRequest;
import com.ajeng.uts_loan.dto.PagingResponse;
import com.ajeng.uts_loan.dto.UpdateCustomerRequest;
import com.ajeng.uts_loan.dto.WebResponse;
import com.ajeng.uts_loan.services.CustomerService;

@RestController
public class CustomerController {

    @Autowired
    private CustomerService customerService;

    @PostMapping("/customers")
    public WebResponse<CustomerResponse> create(@RequestBody CustomerRequest request) {
        CustomerResponse response = customerService.create(request);
        return WebResponse.<CustomerResponse>builder()
                            .success(true)
                            .message("Data Berhasil ditambahkan.")
                            .data(response).build();
    }

    @GetMapping("/customers/find-all-with-filter")
    public WebResponse<List<CustomerResponse>> findAllWithFilter(@RequestParam(value = "accountNumber", required = false) String accountNumber,
                                                                    @RequestParam(value = "customerName", required = false) String customerName,
                                                                    @RequestParam(value = "customerType", required = false) String customerType,
                                                                    @RequestParam(value = "page", defaultValue = "0") Integer page,
                                                                    @RequestParam(value = "size", defaultValue = "10") Integer size){
        FindAllCustomerRequest request = FindAllCustomerRequest.builder()
                                                .page(page)
                                                .size(size)
                                                .accountNumber(accountNumber)
                                                .customerName(customerName)
                                                .customerType(customerType)
                                                .build();

        Page<CustomerResponse> customerResponse = customerService.findAllCustomer(request);

        return WebResponse.<List<CustomerResponse>>builder()
                        .success(true)
                        .message("Data Berhasil Dimuat")
                        .data(customerResponse.getContent())
                        .paging(PagingResponse.builder()
                                                .currentPage(customerResponse.getNumber())
                                                .totalPage(customerResponse.getTotalPages())
                                                .size(customerResponse.getSize())
                                                .build())
                        .build();
    }

    @PutMapping("/customers/{customerId}")
    public WebResponse<CustomerResponse> update(@RequestBody UpdateCustomerRequest request,
                                                @PathVariable("customerId") Integer customerId){
        request.setId(customerId);                                            
        CustomerResponse update = customerService.update(request);

        return WebResponse.<CustomerResponse>builder()
                            .success(true)
                            .message("Data Berhasil Diupdate")
                            .data(update)
                            .build();
    }

    @DeleteMapping("/customers/delete/{customerId}")
    public WebResponse<String> delete(@PathVariable(name = "customerId")Integer customerId){
        customerService.delete(customerId);

        return WebResponse.<String>builder()
                            .success(true)
                            .message("Data Berhasil Dihapus")
                            .data("ok").message("Data berhasil dihapus.").build();
    }
                                                                    
}
