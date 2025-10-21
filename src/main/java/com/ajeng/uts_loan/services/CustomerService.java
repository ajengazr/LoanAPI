package com.ajeng.uts_loan.services;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ajeng.uts_loan.dto.CustomerRequest;
import com.ajeng.uts_loan.dto.CustomerResponse;
import com.ajeng.uts_loan.dto.FindAllCustomerRequest;
import com.ajeng.uts_loan.dto.UpdateCustomerRequest;
import com.ajeng.uts_loan.models.Customer;
import com.ajeng.uts_loan.repositories.CustomerRepository;

import jakarta.persistence.criteria.Predicate;

@Service
public class CustomerService {
    
    @Autowired
    private CustomerRepository customerRepository;

    @Autowired 
    private ValidationServices validationServices;

    @Transactional
    public CustomerResponse create(CustomerRequest request){
        validationServices.validate(request);

        if (customerRepository.existsByAccountNumber(request.getAccountNumber())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Account Number sudah terdaftar");
        }

        Customer customer = new Customer(); 
        if("basic".equalsIgnoreCase(request.getCustomerType()) || "priority".equalsIgnoreCase(request.getCustomerType())){
            customer.setAccountNumber(request.getAccountNumber());
            customer.setCustomerName(request.getCustomerName());
            customer.setPhone(request.getPhone());
            customer.setAddress(request.getAddress());
            customer.setCustomerType(request.getCustomerType());
    
            customerRepository.save(customer);
            return toCustomerResponse(customer);
        }
        
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Type Tidak Tersedia");

    }

    public CustomerResponse toCustomerResponse(Customer customer){
        return CustomerResponse.builder()
                .customerId(customer.getCustomerId())
                .accountNumber(customer.getAccountNumber())
                .customerName(customer.getCustomerName())
                .phone(customer.getPhone())
                .address(customer.getAddress())
                .customerType(customer.getCustomerType())
                .build();   
    }

    @Transactional(readOnly = true)
    public Page<CustomerResponse> findAllCustomer(FindAllCustomerRequest request){
        Specification<Customer> specification = (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if(Objects.nonNull(request.getAccountNumber())){
                predicates.add(builder.like(root.get("accountNumber"), "%" + request.getAccountNumber() + "%"));
            }

            if(Objects.nonNull(request.getCustomerName())){
                predicates.add(builder.like(root.get("customerName"), "%" + request.getCustomerName() + "%"));
            }
            
            if(Objects.nonNull(request.getCustomerType())){
                predicates.add(builder.like(root.get("customerType"), "%" + request.getCustomerType() + "%"));
            }

            return query.where(predicates.toArray(new Predicate[] {})).getRestriction();
        };

        Pageable pageable = PageRequest.of(request.getPage(), request.getSize());
        Page<Customer> customer = customerRepository.findAll(specification,pageable);

        if (customer.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Data customer tidak tersedia.");
        }

        List<CustomerResponse> customerResponses = customer.getContent()
                                                            .stream()
                                                            .map(this::toCustomerResponse)
                                                            .toList();
        
        return new PageImpl<>(customerResponses, pageable, customer.getTotalElements());
    }

    @Transactional
    public CustomerResponse update(UpdateCustomerRequest request){
        validationServices.validate(request);

        Customer customer = customerRepository.findById(request.getId())
                                                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer tidak ditemukan."));
        
        if("basic".equalsIgnoreCase(request.getCustomerType()) || "priority".equalsIgnoreCase(request.getCustomerType())){
            customer.setAccountNumber(request.getAccountNumber());
            customer.setCustomerName(request.getCustomerName());
            customer.setPhone(request.getPhone());
            customer.setAddress(request.getAddress());
            customer.setCustomerType(request.getCustomerType());
            
            customerRepository.save(customer);
            return toCustomerResponse(customer);
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Type Tidak Tersedia");
    }

    @Transactional
    public void delete(Integer customerId){
        Customer customer = customerRepository.findById(customerId)
                                                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer tidak ditemukan"));
        
        customerRepository.delete(customer);
    }
}
