package com.ajeng.uts_loan.services;

import java.time.LocalDate;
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

import com.ajeng.uts_loan.dto.FindAllLoanRequest;
import com.ajeng.uts_loan.dto.LoanActiveResponse;
import com.ajeng.uts_loan.dto.LoanHistoryResponse;
import com.ajeng.uts_loan.dto.LoanRequest;
import com.ajeng.uts_loan.dto.LoanResponse;
import com.ajeng.uts_loan.dto.PaidResponse;
import com.ajeng.uts_loan.dto.PaidResponseByCustomerType;
import com.ajeng.uts_loan.dto.PaymentHistoryResponse;
import com.ajeng.uts_loan.dto.UpdateLoanRequest;
import com.ajeng.uts_loan.exception.DataNotFoundException;
import com.ajeng.uts_loan.models.Customer;
import com.ajeng.uts_loan.models.Loan;
import com.ajeng.uts_loan.repositories.CustomerRepository;
import com.ajeng.uts_loan.repositories.LoanRepository;

import jakarta.persistence.criteria.Predicate;

@Service
public class LoanService {
    
    @Autowired
    private LoanRepository loanRepository;

    @Autowired
    private ValidationServices validationServices;

    @Autowired
    private CustomerRepository customerRepository;


    @Transactional
    public LoanResponse create(LoanRequest request){
        validationServices.validate(request);

        Customer customer = customerRepository.findById(request.getCustomerId())
                                                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer Tidak Ditemukan."));

        Loan loan = new Loan();
        loan.setAmount(request.getAmount());
        loan.setRemain(request.getAmount());
        loan.setStartDate(request.getStartDate());
        loan.setTenor(request.getTenor());
        loan.setCustomer(customer);

        LocalDate dueDate = calculateDueDate(request.getStartDate(), request.getTenor());
        loan.setDueDate(dueDate);

        if(dueDate.isBefore(LocalDate.now())){
            loan.setStatus("Overdue");
        }else{
            loan.setStatus("Active");
        }

        loanRepository.save(loan);
        return toLoanResponse(loan);
    }

    private LocalDate calculateDueDate(LocalDate startDate, String tenor){
        String[] parts = tenor.split(" "); 
        if (parts.length < 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Format tenor tidak valid");
        }

        int value = Integer.parseInt(parts[0]); 
        String unit = parts[1].toLowerCase(); 
    
        return switch (unit) {
            case "hari" -> startDate.plusDays(value);
            case "minggu" -> startDate.plusWeeks(value);
            case "bulan" -> startDate.plusMonths(value);
            case "tahun" -> startDate.plusYears(value);
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Satuan tenor tidak valid");
        };    
    }

    public LoanResponse toLoanResponse(Loan loan){
        return LoanResponse.builder()
                    .loanId(loan.getLoanId())
                    .customerId(loan.getCustomer().getCustomerId())
                    .amount(loan.getAmount())
                    .tenor(loan.getTenor())
                    .startDate(loan.getStartDate())
                    .dueDate(loan.getDueDate())
                    .remain(loan.getRemain())
                    .status(loan.getStatus())
                    .build();
    }

    @Transactional(readOnly = true)
    public Page<LoanResponse> findAllLoan(FindAllLoanRequest request) {
        Specification<Loan> specification = (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (Objects.nonNull(request.getCustomerId())) {
                predicates.add(builder.equal(root.get("customer").get("customerId"), request.getCustomerId()));
            }

            if (Objects.nonNull(request.getStatus())) {
                predicates.add(builder.like(root.get("status"), "%" + request.getStatus() + "%"));
            }

            if (Objects.nonNull(request.getTenor())) {
                predicates.add(builder.like(root.get("tenor"), "%" + request.getTenor() + "%"));
            }

            return query.where(predicates.toArray(new Predicate[] {})).getRestriction();
        };

        Pageable pageable = PageRequest.of(request.getPage(), request.getSize());
        Page<Loan> loan = loanRepository.findAll(specification, pageable);

        if (loan.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Data loan tidak tersedia.");
        }

        List<LoanResponse> loanResponses = loan.getContent().stream()
                .map(this::toLoanResponse).toList();

        return new PageImpl<>(loanResponses, pageable, loan.getTotalElements());
    }

    @Transactional
    public LoanResponse update(UpdateLoanRequest request){
        validationServices.validate(request);

        Loan loan = loanRepository.findById(request.getLoanId())
                                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Loan not found."));
                                
        if(request.getAmount() < loan.getRemain()){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Jumlah pinjaman tidak boleh lebih kecil dari sisa pinjaman");
        }

        Integer amountUpdate = request.getAmount() - loan.getAmount();
        Integer tampRemain = loan.getRemain();
        Integer resultRemain = amountUpdate + tampRemain;

        loan.setAmount(request.getAmount());
        loan.setStartDate(request.getStarDate());
        loan.setRemain(resultRemain);
        loan.setTenor(request.getTenor());
        LocalDate dueDate = calculateDueDate(request.getStarDate(), request.getTenor());
        loan.setDueDate(dueDate);

        if(dueDate.isBefore(LocalDate.now())){
            loan.setStatus("Overdue");
        }else{
            loan.setStatus("Active");
        }

        loanRepository.save(loan);

        return toLoanResponse(loan);
    }

    @Transactional
    public void delete(Integer loanId){
        Loan loan = loanRepository.findById(loanId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pinjaman tidak ditemukan"));
        loanRepository.delete(loan);
    }

    @Transactional(readOnly = true)
    public List<LoanActiveResponse> loanActive(String request){
        Specification<Loan> specification = (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if(Objects.nonNull(request)){
                predicates.add(builder.like(root.get("status"), "%" + request + "%"));
            }
            return query.where(predicates.toArray(new Predicate[] {})).getRestriction();
        };

        List<Loan> loan = loanRepository.findAll(specification);

        if (loan.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Data loan tidak tersedia.");
        }


        return loan.stream()
                    .map(this::toLoanActive)
                    .toList();
    }

    public LoanActiveResponse toLoanActive(Loan loan){
        return LoanActiveResponse.builder()
                            .loanId(loan.getLoanId())
                            .customerId(loan.getCustomer().getCustomerId())
                            .accountNumber(loan.getCustomer().getAccountNumber())
                            .customerName(loan.getCustomer().getCustomerName())
                            .amount(loan.getAmount())
                            .remain(loan.getRemain())
                            .startDate(loan.getStartDate())
                            .dueDate(loan.getDueDate())
                            .status(loan.getStatus())
                            .build();

    }

    @Transactional(readOnly = true)
    public PaidResponse loanReport(){
        List<Loan> loans = loanRepository.findAll();
        
        Integer totalPaid = 0;
        Integer totalUnpaid = 0;
        
        for (Loan loan : loans) {
            totalPaid += loan.getAmount() - loan.getRemain();
            totalUnpaid += loan.getRemain();
        }

        return PaidResponse.builder()
                            .totalPaid(totalPaid)
                            .totalUnpaid(totalUnpaid)
                            .build();

    }

    @Transactional
    public PaidResponseByCustomerType loanReportByCustomerType(String customerType){
        List<Customer> customers = customerRepository.findAllByCustomerType(customerType);

        if(customers.isEmpty()){
            throw new DataNotFoundException("Customers dengan type " + customerType + " Tidak Ditemukan");
        }

        List<Loan> loans = loanRepository.findAllByCustomerIn(customers);

        if(loans.isEmpty()){
            throw new DataNotFoundException("Loans Tidak Ditemukan"); 
        }

        Integer totalPaid = 0;
        Integer totalUnpaid = 0;

        for (Loan loan : loans) {
            totalPaid += loan.getAmount() - loan.getRemain();
            totalUnpaid += loan.getRemain();
        }

        return PaidResponseByCustomerType.builder().customerType(customerType)
                                                    .totalPaid(totalPaid)
                                                    .totalUnpaid(totalUnpaid)
                                                    .build();
    }

    @Transactional(readOnly = true)
    public List<LoanHistoryResponse> getAllLoan(String accountNumber) {
        Customer customer = customerRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found"));
    
        List<Loan> loans = loanRepository.findAllByCustomer(customer);
    
        if (loans.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No loans found for this customer");
        }
    
        return loans.stream().map(loan -> {
    
            List<PaymentHistoryResponse> paymentHistoryResponses = loan.getPayments().stream()
                    .map(payment -> new PaymentHistoryResponse(
                            payment.getPaymentId(),
                            payment.getAmount(),
                            payment.getPaymentDate(),
                            payment.getPaymentMethod()))
                    .toList();
    
            return new LoanHistoryResponse(
                    loan.getLoanId(),
                    loan.getAmount(),
                    loan.getRemain(),
                    loan.getStartDate(),
                    loan.getDueDate(),
                    loan.getTenor(),
                    loan.getStatus(),
                    paymentHistoryResponses);
        }).toList();
    }
}
