package com.ajeng.uts_loan.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.ajeng.uts_loan.dto.LoanRequest;
import com.ajeng.uts_loan.dto.LoanResponse;
import com.ajeng.uts_loan.dto.PortfolioReportResponse;
import com.ajeng.uts_loan.dto.PortfolioTotals;
import com.ajeng.uts_loan.dto.UpdateLoanRequest;
import com.ajeng.uts_loan.enums.LoanStatus;
import com.ajeng.uts_loan.models.Customer;
import com.ajeng.uts_loan.models.Loan;
import com.ajeng.uts_loan.repositories.CustomerRepository;
import com.ajeng.uts_loan.repositories.LoanRepository;
import com.ajeng.uts_loan.repositories.PaymentRepository;

@ExtendWith(MockitoExtension.class)
class LoanServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 9, 13);

    @Mock
    private LoanRepository loanRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private PaymentRepository paymentRepository;

    private LoanService loanService;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-09-13T00:00:00Z"), ZoneOffset.UTC);
        loanService = new LoanService(loanRepository, customerRepository, paymentRepository, clock);
    }

    private Customer customer() {
        Customer customer = new Customer();
        customer.setCustomerId(1);
        customer.setAccountNumber("12345678");
        customer.setCustomerName("Budi Santoso");
        return customer;
    }

    private Loan loan(String amount, String remain) {
        Loan loan = new Loan();
        loan.setLoanId(10);
        loan.setCustomer(customer());
        loan.setAmount(new BigDecimal(amount));
        loan.setRemain(new BigDecimal(remain));
        loan.setStartDate(TODAY.minusMonths(2));
        loan.setDueDate(TODAY.plusMonths(4));
        loan.setTenor("6 bulan");
        loan.setStatus(LoanStatus.ACTIVE);
        return loan;
    }

    private void echoSave() {
        when(loanRepository.save(any(Loan.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    @DisplayName("pinjaman baru menetapkan sisa sama dengan pokok dan menghitung jatuh tempo dari tenor")
    void pembuatanPinjaman() {
        when(customerRepository.findById(1)).thenReturn(Optional.of(customer()));
        echoSave();

        LoanResponse response = loanService.create(LoanRequest.builder()
                .customerId(1)
                .amount(new BigDecimal("5000000"))
                .startDate(LocalDate.of(2026, 9, 1))
                .tenor("6 bulan")
                .build());

        assertThat(response.getAmount()).isEqualByComparingTo("5000000.00");
        assertThat(response.getRemain()).isEqualByComparingTo("5000000.00");
        assertThat(response.getPaidAmount()).isEqualByComparingTo("0.00");
        assertThat(response.getDueDate()).isEqualTo(LocalDate.of(2027, 3, 1));
        assertThat(response.getStatus()).isEqualTo(LoanStatus.ACTIVE);
    }

    @Test
    @DisplayName("pinjaman yang jatuh temponya sudah lewat langsung berstatus OVERDUE")
    void pembuatanPinjamanTertunggak() {
        when(customerRepository.findById(1)).thenReturn(Optional.of(customer()));
        echoSave();

        LoanResponse response = loanService.create(LoanRequest.builder()
                .customerId(1)
                .amount(new BigDecimal("2000000"))
                .startDate(LocalDate.of(2026, 1, 1))
                .tenor("3 bulan")
                .build());

        assertThat(response.getStatus()).isEqualTo(LoanStatus.OVERDUE);
    }

    @Test
    @DisplayName("pokok baru yang lebih kecil dari jumlah terbayar ditolak, bukan menghasilkan sisa negatif")
    void pokokLebihKecilDariTerbayarDitolak() {
        // Pokok 1.000.000 dengan sisa 400.000 berarti sudah dibayar 600.000.
        Loan loan = loan("1000000.00", "400000.00");
        when(loanRepository.findByIdWithCustomer(10)).thenReturn(Optional.of(loan));

        assertThatThrownBy(() -> loanService.update(10, UpdateLoanRequest.builder()
                .amount(new BigDecimal("500000"))
                .startDate(TODAY.minusMonths(2))
                .tenor("6 bulan")
                .build()))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("sudah dibayar");

        assertThat(loan.getRemain()).isEqualByComparingTo("400000.00");
    }

    @Test
    @DisplayName("penyuntingan pokok menurunkan ulang sisa dari jumlah yang sudah dibayar")
    void penyuntinganPokok() {
        Loan loan = loan("1000000.00", "400000.00");
        when(loanRepository.findByIdWithCustomer(10)).thenReturn(Optional.of(loan));
        echoSave();

        LoanResponse response = loanService.update(10, UpdateLoanRequest.builder()
                .amount(new BigDecimal("1500000"))
                .startDate(TODAY.minusMonths(2))
                .tenor("12 bulan")
                .build());

        // Sudah dibayar 600.000, jadi sisa menjadi 1.500.000 - 600.000.
        assertThat(response.getRemain()).isEqualByComparingTo("900000.00");
        assertThat(response.getPaidAmount()).isEqualByComparingTo("600000.00");
    }

    @Test
    @DisplayName("pokok yang disamakan dengan jumlah terbayar menutup pinjaman")
    void pokokSamaDenganTerbayar() {
        Loan loan = loan("1000000.00", "400000.00");
        when(loanRepository.findByIdWithCustomer(10)).thenReturn(Optional.of(loan));
        echoSave();

        LoanResponse response = loanService.update(10, UpdateLoanRequest.builder()
                .amount(new BigDecimal("600000"))
                .startDate(TODAY.minusMonths(2))
                .tenor("6 bulan")
                .build());

        assertThat(response.getRemain()).isEqualByComparingTo("0.00");
        assertThat(response.getStatus()).isEqualTo(LoanStatus.COMPLETED);
    }

    @Test
    @DisplayName("pinjaman yang sudah punya pembayaran tidak boleh dihapus")
    void penghapusanDitolakBilaAdaPembayaran() {
        Loan loan = loan("1000000.00", "400000.00");
        when(loanRepository.findByIdWithCustomer(10)).thenReturn(Optional.of(loan));
        when(paymentRepository.existsByLoan(loan)).thenReturn(true);

        assertThatThrownBy(() -> loanService.delete(10))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);

        verify(loanRepository, never()).delete(any(Loan.class));
    }

    @Test
    @DisplayName("laporan portofolio kosong dibalas nol, bukan null")
    void laporanPortofolioKosong() {
        when(loanRepository.sumPortfolio()).thenReturn(new PortfolioTotals(null, null));

        PortfolioReportResponse response = loanService.portfolioReport(null);

        assertThat(response.getTotalPaid()).isEqualByComparingTo("0.00");
        assertThat(response.getTotalUnpaid()).isEqualByComparingTo("0.00");
    }

    @Test
    @DisplayName("laporan portofolio menjumlahkan nilai yang jauh melampaui batas Integer")
    void laporanPortofolioMelampauiBatasInteger() {
        // Sekitar 9 triliun rupiah: pada versi sebelumnya angka ini meluap dan
        // dibalas sebagai bilangan negatif tanpa peringatan apa pun.
        when(loanRepository.sumPortfolio())
                .thenReturn(new PortfolioTotals(new BigDecimal("4000000000000"), new BigDecimal("5000000000000")));

        PortfolioReportResponse response = loanService.portfolioReport(null);

        assertThat(response.getTotalPaid()).isEqualByComparingTo("4000000000000.00");
        assertThat(response.getTotalUnpaid()).isEqualByComparingTo("5000000000000.00");
    }
}
