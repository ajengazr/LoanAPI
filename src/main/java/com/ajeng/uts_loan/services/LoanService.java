package com.ajeng.uts_loan.services;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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

import com.ajeng.uts_loan.dto.FindAllLoanRequest;
import com.ajeng.uts_loan.dto.LoanHistoryResponse;
import com.ajeng.uts_loan.dto.LoanRequest;
import com.ajeng.uts_loan.dto.LoanResponse;
import com.ajeng.uts_loan.dto.PaymentHistoryResponse;
import com.ajeng.uts_loan.dto.PortfolioReportResponse;
import com.ajeng.uts_loan.dto.PortfolioTotals;
import com.ajeng.uts_loan.dto.UpdateLoanRequest;
import com.ajeng.uts_loan.enums.CustomerType;
import com.ajeng.uts_loan.models.Customer;
import com.ajeng.uts_loan.models.Loan;
import com.ajeng.uts_loan.repositories.CustomerRepository;
import com.ajeng.uts_loan.repositories.LoanRepository;
import com.ajeng.uts_loan.repositories.PaymentRepository;
import com.ajeng.uts_loan.support.Money;
import com.ajeng.uts_loan.support.TenorCalculator;

import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;

@Service
public class LoanService {

    private final LoanRepository loanRepository;
    private final CustomerRepository customerRepository;
    private final PaymentRepository paymentRepository;
    private final Clock clock;

    public LoanService(LoanRepository loanRepository, CustomerRepository customerRepository,
            PaymentRepository paymentRepository, Clock clock) {
        this.loanRepository = loanRepository;
        this.customerRepository = customerRepository;
        this.paymentRepository = paymentRepository;
        this.clock = clock;
    }

    @Transactional
    public LoanResponse create(LoanRequest request) {
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Nasabah dengan id " + request.getCustomerId() + " tidak ditemukan"));

        BigDecimal amount = requirePositive(Money.normalize(request.getAmount()), "amount");

        Loan loan = new Loan();
        loan.setCustomer(customer);
        loan.setAmount(amount);
        loan.setRemain(amount);
        loan.setStartDate(request.getStartDate());
        loan.setTenor(TenorCalculator.normalize(request.getTenor()));
        loan.setDueDate(TenorCalculator.dueDateFrom(request.getStartDate(), request.getTenor()));
        loan.recalculateStatus(today());

        return toLoanResponse(loanRepository.save(loan));
    }

    @Transactional(readOnly = true)
    public LoanResponse findById(Integer loanId) {
        return toLoanResponse(requireLoan(loanId));
    }

    @Transactional(readOnly = true)
    public Page<LoanResponse> findAllLoan(FindAllLoanRequest request) {
        Specification<Loan> specification = (root, query, builder) -> {
            // Nasabah ikut diambil dalam kueri yang sama supaya pemetaan respons
            // tidak memicu satu kueri tambahan per baris. Dilewati pada kueri
            // hitung, karena count tidak boleh membawa fetch join.
            if (query != null && !Long.class.equals(query.getResultType())
                    && !long.class.equals(query.getResultType())) {
                root.fetch("customer", JoinType.LEFT);
            }

            List<Predicate> predicates = new ArrayList<>();

            if (Objects.nonNull(request.getCustomerId())) {
                predicates.add(builder.equal(root.get("customer").get("customerId"), request.getCustomerId()));
            }

            if (Objects.nonNull(request.getStatus())) {
                predicates.add(builder.equal(root.get("status"), request.getStatus()));
            }

            if (Objects.nonNull(request.getTenor())) {
                predicates.add(builder.like(builder.lower(root.get("tenor")),
                        "%" + request.getTenor().toLowerCase(Locale.ROOT) + "%"));
            }

            return builder.and(predicates.toArray(new Predicate[0]));
        };

        Pageable pageable = PageRequest.of(request.getPage(), request.getSize(), Sort.by("loanId").descending());

        return loanRepository.findAll(specification, pageable).map(this::toLoanResponse);
    }

    /**
     * Penyuntingan pinjaman.
     *
     * <p>Sisa tidak lagi dihitung dari selisih berantai, melainkan diturunkan
     * ulang dari pokok baru dikurangi jumlah yang sudah dibayar. Bentuk ini
     * benar menurut konstruksi: mustahil menghasilkan sisa negatif.
     */
    @Transactional
    public LoanResponse update(Integer loanId, UpdateLoanRequest request) {
        Loan loan = requireLoan(loanId);

        BigDecimal newAmount = requirePositive(Money.normalize(request.getAmount()), "amount");
        BigDecimal alreadyPaid = loan.paidAmount();

        if (newAmount.compareTo(alreadyPaid) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Pokok pinjaman tidak boleh lebih kecil dari jumlah yang sudah dibayar (" + alreadyPaid + ")");
        }

        loan.setAmount(newAmount);
        loan.setRemain(newAmount.subtract(alreadyPaid));
        loan.setStartDate(request.getStartDate());
        loan.setTenor(TenorCalculator.normalize(request.getTenor()));
        loan.setDueDate(TenorCalculator.dueDateFrom(request.getStartDate(), request.getTenor()));
        loan.recalculateStatus(today());

        return toLoanResponse(loanRepository.save(loan));
    }

    /**
     * Penghapusan pinjaman, ditolak bila sudah ada pembayaran tercatat.
     * Pembayaran adalah catatan keuangan; membuangnya lewat penghapusan
     * berantai akan menghilangkan jejak audit.
     */
    @Transactional
    public void delete(Integer loanId) {
        Loan loan = requireLoan(loanId);

        if (paymentRepository.existsByLoan(loan)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Pinjaman tidak dapat dihapus karena sudah memiliki riwayat pembayaran");
        }

        loanRepository.delete(loan);
    }

    /** Laporan portofolio. Penjumlahan dikerjakan basis data, bukan di heap. */
    @Transactional(readOnly = true)
    public PortfolioReportResponse portfolioReport(CustomerType customerType) {
        PortfolioTotals totals = customerType == null
                ? loanRepository.sumPortfolio()
                : loanRepository.sumPortfolioByCustomerType(customerType);

        return PortfolioReportResponse.builder()
                .customerType(customerType)
                .totalPaid(Money.orZero(totals.totalPaid()))
                .totalUnpaid(Money.orZero(totals.totalUnpaid()))
                .build();
    }

    @Transactional(readOnly = true)
    public List<LoanHistoryResponse> loanHistory(Integer customerId) {
        // Memastikan nasabahnya memang ada, supaya id asing dibalas 404 alih-alih
        // daftar kosong yang menyesatkan.
        if (!customerRepository.existsById(customerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Nasabah dengan id " + customerId + " tidak ditemukan");
        }

        return loanRepository.findHistoryByCustomerId(customerId).stream()
                .map(this::toLoanHistoryResponse)
                .toList();
    }

    Loan requireLoan(Integer loanId) {
        return loanRepository.findByIdWithCustomer(loanId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Pinjaman dengan id " + loanId + " tidak ditemukan"));
    }

    private BigDecimal requirePositive(BigDecimal value, String fieldName) {
        if (value == null || value.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " harus lebih besar dari nol");
        }
        return value;
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    public LoanResponse toLoanResponse(Loan loan) {
        Customer customer = loan.getCustomer();

        return LoanResponse.builder()
                .loanId(loan.getLoanId())
                .customerId(customer.getCustomerId())
                .accountNumber(customer.getAccountNumber())
                .customerName(customer.getCustomerName())
                .amount(loan.getAmount())
                .remain(loan.getRemain())
                .paidAmount(loan.paidAmount())
                .startDate(loan.getStartDate())
                .dueDate(loan.getDueDate())
                .tenor(loan.getTenor())
                .status(loan.getStatus())
                .build();
    }

    private LoanHistoryResponse toLoanHistoryResponse(Loan loan) {
        List<PaymentHistoryResponse> payments = loan.getPayments().stream()
                .map(payment -> PaymentHistoryResponse.builder()
                        .paymentId(payment.getPaymentId())
                        .amount(payment.getAmount())
                        .paymentDate(payment.getPaymentDate())
                        .paymentMethod(payment.getPaymentMethod())
                        .build())
                .sorted((left, right) -> right.getPaymentDate().compareTo(left.getPaymentDate()))
                .toList();

        return LoanHistoryResponse.builder()
                .loanId(loan.getLoanId())
                .amount(loan.getAmount())
                .remain(loan.getRemain())
                .paidAmount(loan.paidAmount())
                .startDate(loan.getStartDate())
                .dueDate(loan.getDueDate())
                .tenor(loan.getTenor())
                .status(loan.getStatus())
                .paymentHistory(payments)
                .build();
    }
}
