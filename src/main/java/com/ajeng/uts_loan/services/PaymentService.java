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

import com.ajeng.uts_loan.dto.FindAllPaymentRequest;
import com.ajeng.uts_loan.dto.PaymentRequest;
import com.ajeng.uts_loan.dto.PaymentResponse;
import com.ajeng.uts_loan.dto.UpdatePaymentRequest;
import com.ajeng.uts_loan.models.Loan;
import com.ajeng.uts_loan.models.Payment;
import com.ajeng.uts_loan.repositories.LoanRepository;
import com.ajeng.uts_loan.repositories.PaymentRepository;

import jakarta.persistence.criteria.Predicate;

@Service
public class PaymentService {
    @Autowired
    private ValidationServices validationServices;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private LoanRepository loanRepository;

    @Transactional
    public PaymentResponse create(PaymentRequest request) {
        validationServices.validate(request);

        Loan loan = loanRepository.findById(request.getLoanId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer Tidak Ditemukan"));

        if ("completed".equalsIgnoreCase(loan.getStatus()) ) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Pinjaman telah Lunas");
        }

        if(request.getAmount() > loan.getRemain()){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid");
        }

        if("credit card".equalsIgnoreCase((request.getPaymentMethod())) || "bank transfer".equalsIgnoreCase(request.getPaymentMethod()) || "e-wallet".equalsIgnoreCase(request.getPaymentMethod())){
            if(request.getAmount() == loan.getRemain()){
                loan.setStatus("Completed");
            }
    
            Payment payment = new Payment();
            payment.setAmount(request.getAmount());
            payment.setPaymentDate(request.getPaymentDate());
            payment.setPaymentMethod(request.getPaymentMethod());
            payment.setLoan(loan);
            paymentRepository.save(payment);
    
            Integer updateRemain = loan.getRemain() - request.getAmount();
            String message = null;
    
            if(updateRemain == 0){
                message = "Pinjaman Anda Telah Lunas";
                loan.setStatus("Completed");
            }
    
            loan.setRemain(updateRemain);
            loanRepository.save(loan);
            return toPaymentResponse(payment, message);
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment Method Tidak Tersedia");
    }

    public PaymentResponse toPaymentResponse(Payment payment, String message) {
        PaymentResponse response = PaymentResponse.builder()
                .paymentId(payment.getPaymentId())
                .amount(payment.getAmount())
                .paymentDate(payment.getPaymentDate())
                .paymentMethod(payment.getPaymentMethod())
                .loanId(payment.getLoan().getLoanId())
                .build();

        if (message != null) {
            response.setMessage(message);
        }
        return response;
    }

    public PaymentResponse toPaymentResponse2(Payment payment) {

        return PaymentResponse.builder()
                .paymentId(payment.getPaymentId())
                .amount(payment.getAmount())
                .paymentDate(payment.getPaymentDate())
                .paymentMethod(payment.getPaymentMethod())
                .loanId(payment.getLoan().getLoanId())
                .build();

    }

    @Transactional
    public PaymentResponse update(UpdatePaymentRequest request){
        validationServices.validate(request);

        Payment payment = paymentRepository.findById(request.getPaymentId())
                                            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pembayaran tidak ditemukan"));

        Loan loan = loanRepository.findById(payment.getLoan().getLoanId())
                                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Loan Tidak Ditemukan"));

        if ("completed".equalsIgnoreCase(loan.getStatus()) ) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Pinjaman telah Lunas");
        }

        if(request.getAmount() > loan.getRemain()){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid");
        }

        if("credit card".equalsIgnoreCase((request.getPaymentMethod())) || "bank transfer".equalsIgnoreCase(request.getPaymentMethod()) || "e-wallet".equalsIgnoreCase(request.getPaymentMethod())){
            if(request.getAmount() > payment.getAmount()){
                Integer updateRemain = request.getAmount() - payment.getAmount();
                Integer resultRemain = loan.getRemain() - updateRemain;
                if(resultRemain == 0) loan.setStatus("Completed");
                loan.setRemain(resultRemain);
                loanRepository.save(loan);
            }else if(payment.getAmount() > request.getAmount()){
                Integer updateRemain = payment.getAmount() - request.getAmount();
                Integer resultRemain = loan.getRemain() - updateRemain;
                if(resultRemain == 0) loan.setStatus("Completed");
                loan.setRemain(resultRemain);
                loanRepository.save(loan);
            }
            
            payment.setAmount((request.getAmount()));
            payment.setPaymentDate((request.getPaymenDate()));
            payment.setPaymentMethod((request.getPaymentMethod()));
            paymentRepository.save(payment);

            return toPaymentResponse(payment, "Data Berhasil Diupdate");
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment Method Tidak Tersedia");
    }

    @Transactional
    public void delete(Integer paymentId){
        Payment payment = paymentRepository.findById(paymentId)
                                            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tidak Ada Payment Yang Cocok."));
        paymentRepository.delete(payment);
    }

    @Transactional(readOnly = true)
    public Page<PaymentResponse> findAllPayment(FindAllPaymentRequest request){
        Specification<Payment> specification = (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if(Objects.nonNull(request.getLoadId())){
                predicates.add(builder.equal(root.get("loan").get("loanId"), request.getLoadId()));
            }

            if(Objects.nonNull(request.getPaymentDate())){
                predicates.add(builder.equal(root.get("paymentDate"), request.getPaymentDate()));
            }

            if(Objects.nonNull(request.getPaymentMethod())){
                predicates.add(builder.like(builder.lower(root.get("paymentMethod")), "%" + request.getPaymentMethod().toLowerCase() + "%"));
            }

            return query.where(predicates.toArray(new Predicate[] {})).getRestriction();
        };

        Pageable pageable = PageRequest.of(request.getPage(), request.getSize());
        Page<Payment> payment = paymentRepository.findAll(specification, pageable);
        List<PaymentResponse> paymentResponses = payment.getContent()
                                                .stream()
                                                .map(this::toPaymentResponse2)
                                                .toList();

        return new PageImpl<>(paymentResponses, pageable, payment.getTotalElements());
    }

}
