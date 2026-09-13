package com.ajeng.uts_loan.services;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ajeng.uts_loan.dto.FindAllPaymentRequest;
import com.ajeng.uts_loan.dto.PaymentRequest;
import com.ajeng.uts_loan.dto.PaymentResponse;
import com.ajeng.uts_loan.dto.UpdatePaymentRequest;
import com.ajeng.uts_loan.enums.LoanStatus;
import com.ajeng.uts_loan.models.Loan;
import com.ajeng.uts_loan.models.Payment;
import com.ajeng.uts_loan.repositories.LoanRepository;
import com.ajeng.uts_loan.repositories.PaymentRepository;
import com.ajeng.uts_loan.support.Money;

import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;

/**
 * Pembukuan pembayaran.
 *
 * <p>Seluruh jalur tulis di kelas ini mengikuti satu aturan yang sama: sisa
 * pinjaman selalu dihitung ulang dari keadaan tanpa pembayaran yang sedang
 * diproses, lalu dikurangi nominal barunya. Versi sebelumnya memakai selisih
 * berantai yang arahnya salah pada koreksi menurun dan tidak dikembalikan sama
 * sekali saat pembayaran dihapus.
 */
@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final LoanRepository loanRepository;
    private final Clock clock;

    public PaymentService(PaymentRepository paymentRepository, LoanRepository loanRepository, Clock clock) {
        this.paymentRepository = paymentRepository;
        this.loanRepository = loanRepository;
        this.clock = clock;
    }

    @Transactional
    public PaymentResponse create(PaymentRequest request) {
        Loan loan = loanRepository.findById(request.getLoanId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Pinjaman dengan id " + request.getLoanId() + " tidak ditemukan"));

        if (loan.getStatus() == LoanStatus.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Pinjaman ini sudah lunas");
        }

        BigDecimal amount = requirePositive(Money.normalize(request.getAmount()));

        if (amount.compareTo(loan.getRemain()) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Nominal pembayaran melebihi sisa pinjaman (" + loan.getRemain() + ")");
        }

        Payment payment = new Payment();
        payment.setLoan(loan);
        payment.setAmount(amount);
        payment.setPaymentDate(request.getPaymentDate());
        payment.setPaymentMethod(request.getPaymentMethod());
        paymentRepository.save(payment);

        loan.setRemain(loan.getRemain().subtract(amount));
        loan.recalculateStatus(today());
        loanRepository.save(loan);

        return toPaymentResponse(payment, loan);
    }

    @Transactional(readOnly = true)
    public PaymentResponse findById(Integer paymentId) {
        Payment payment = requirePayment(paymentId);
        return toPaymentResponse(payment, payment.getLoan());
    }

    @Transactional(readOnly = true)
    public Page<PaymentResponse> findAllPayment(FindAllPaymentRequest request) {
        Specification<Payment> specification = (root, query, builder) -> {
            if (query != null && !Long.class.equals(query.getResultType())
                    && !long.class.equals(query.getResultType())) {
                root.fetch("loan", JoinType.LEFT);
            }

            List<Predicate> predicates = new ArrayList<>();

            if (Objects.nonNull(request.getLoanId())) {
                predicates.add(builder.equal(root.get("loan").get("loanId"), request.getLoanId()));
            }

            if (Objects.nonNull(request.getPaymentDate())) {
                predicates.add(builder.equal(root.get("paymentDate"), request.getPaymentDate()));
            }

            if (Objects.nonNull(request.getPaymentMethod())) {
                predicates.add(builder.equal(root.get("paymentMethod"), request.getPaymentMethod()));
            }

            return builder.and(predicates.toArray(new Predicate[0]));
        };

        Pageable pageable = PageRequest.of(request.getPage(), request.getSize(), Sort.by("paymentId").descending());

        return paymentRepository.findAll(specification, pageable)
                .map(payment -> toPaymentResponse(payment, payment.getLoan()));
    }

    /**
     * Koreksi pembayaran.
     *
     * <p>Tidak ada penjaga "pinjaman sudah lunas" di sini, dan itu disengaja:
     * justru pembayaran yang melunasi sebuah pinjamanlah yang paling mungkin
     * perlu dikoreksi. Penjaga tersebut pada versi sebelumnya membuat kekeliruan
     * pencatatan menjadi mustahil diperbaiki.
     */
    @Transactional
    public PaymentResponse update(Integer paymentId, UpdatePaymentRequest request) {
        Payment payment = requirePayment(paymentId);
        Loan loan = payment.getLoan();

        BigDecimal newAmount = requirePositive(Money.normalize(request.getAmount()));

        // Keadaan pinjaman seandainya pembayaran ini belum pernah dibukukan.
        BigDecimal remainWithoutThisPayment = loan.getRemain().add(payment.getAmount());

        if (newAmount.compareTo(remainWithoutThisPayment) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Nominal koreksi melebihi batas yang tersedia untuk pinjaman ini ("
                            + remainWithoutThisPayment + ")");
        }

        loan.setRemain(remainWithoutThisPayment.subtract(newAmount));
        loan.recalculateStatus(today());
        loanRepository.save(loan);

        payment.setAmount(newAmount);
        payment.setPaymentDate(request.getPaymentDate());
        payment.setPaymentMethod(request.getPaymentMethod());
        paymentRepository.save(payment);

        return toPaymentResponse(payment, loan);
    }

    /**
     * Pembatalan pembayaran. Nominalnya dikembalikan ke sisa pinjaman dan status
     * dihitung ulang, sehingga pinjaman yang tadinya lunas terbuka kembali.
     */
    @Transactional
    public void delete(Integer paymentId) {
        Payment payment = requirePayment(paymentId);
        Loan loan = payment.getLoan();

        loan.setRemain(loan.getRemain().add(payment.getAmount()));
        loan.recalculateStatus(today());
        loanRepository.save(loan);

        paymentRepository.delete(payment);
    }

    private Payment requirePayment(Integer paymentId) {
        return paymentRepository.findByIdWithLoan(paymentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Pembayaran dengan id " + paymentId + " tidak ditemukan"));
    }

    private BigDecimal requirePositive(BigDecimal value) {
        if (value == null || value.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Nominal pembayaran harus lebih besar dari nol");
        }
        return value;
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    public PaymentResponse toPaymentResponse(Payment payment, Loan loan) {
        return PaymentResponse.builder()
                .paymentId(payment.getPaymentId())
                .loanId(loan.getLoanId())
                .amount(payment.getAmount())
                .paymentDate(payment.getPaymentDate())
                .paymentMethod(payment.getPaymentMethod())
                .loanRemain(loan.getRemain())
                .loanStatus(loan.getStatus())
                .build();
    }
}
