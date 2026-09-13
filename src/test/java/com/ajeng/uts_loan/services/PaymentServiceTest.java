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
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.ajeng.uts_loan.dto.PaymentRequest;
import com.ajeng.uts_loan.dto.PaymentResponse;
import com.ajeng.uts_loan.dto.UpdatePaymentRequest;
import com.ajeng.uts_loan.enums.LoanStatus;
import com.ajeng.uts_loan.enums.PaymentMethod;
import com.ajeng.uts_loan.models.Customer;
import com.ajeng.uts_loan.models.Loan;
import com.ajeng.uts_loan.models.Payment;
import com.ajeng.uts_loan.repositories.LoanRepository;
import com.ajeng.uts_loan.repositories.PaymentRepository;

/**
 * Pengujian atas kelima cacat P0 pada pembukuan pembayaran.
 *
 * <p>Seluruh nominal sengaja jauh di atas 127, angka tertinggi yang di-cache
 * Java untuk Integer. Pada versi sebelumnya, perbandingan pelunasan memakai
 * operator == antar Integer sehingga hanya bekerja di bawah ambang itu.
 */
@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 9, 13);

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private LoanRepository loanRepository;

    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-09-13T00:00:00Z"), ZoneOffset.UTC);
        paymentService = new PaymentService(paymentRepository, loanRepository, clock);
    }

    private Loan loan(String amount, String remain, LoanStatus status, LocalDate dueDate) {
        Customer customer = new Customer();
        customer.setCustomerId(1);
        customer.setAccountNumber("12345678");
        customer.setCustomerName("Siti Rahayu");

        Loan loan = new Loan();
        loan.setLoanId(10);
        loan.setCustomer(customer);
        loan.setAmount(new BigDecimal(amount));
        loan.setRemain(new BigDecimal(remain));
        loan.setStartDate(TODAY.minusMonths(1));
        loan.setDueDate(dueDate);
        loan.setTenor("6 bulan");
        loan.setStatus(status);
        return loan;
    }

    private Payment payment(Loan loan, String amount) {
        Payment payment = new Payment();
        payment.setPaymentId(99);
        payment.setLoan(loan);
        payment.setAmount(new BigDecimal(amount));
        payment.setPaymentDate(TODAY.minusDays(3));
        payment.setPaymentMethod(PaymentMethod.BANK_TRANSFER);
        return payment;
    }

    private PaymentRequest request(String amount) {
        return PaymentRequest.builder()
                .loanId(10)
                .amount(new BigDecimal(amount))
                .paymentDate(TODAY)
                .paymentMethod(PaymentMethod.BANK_TRANSFER)
                .build();
    }

    @Nested
    @DisplayName("Pencatatan pembayaran")
    class Create {

        @Test
        @DisplayName("nominal negatif ditolak dan sisa pinjaman tidak berubah")
        void nominalNegatifDitolak() {
            Loan loan = loan("1000000.00", "1000000.00", LoanStatus.ACTIVE, TODAY.plusMonths(5));
            when(loanRepository.findById(10)).thenReturn(Optional.of(loan));

            assertThatThrownBy(() -> paymentService.create(request("-100000.00")))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("lebih besar dari nol");

            // Inilah cacat aslinya: dulu nominal minus lolos dan justru menaikkan sisa.
            assertThat(loan.getRemain()).isEqualByComparingTo("1000000.00");
            verify(paymentRepository, never()).save(any());
        }

        @Test
        @DisplayName("nominal melebihi sisa ditolak")
        void nominalMelebihiSisaDitolak() {
            Loan loan = loan("1000000.00", "400000.00", LoanStatus.ACTIVE, TODAY.plusMonths(5));
            when(loanRepository.findById(10)).thenReturn(Optional.of(loan));

            assertThatThrownBy(() -> paymentService.create(request("500000.00")))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("melebihi sisa pinjaman");
        }

        @Test
        @DisplayName("pembayaran sebagian mengurangi sisa dan pinjaman tetap aktif")
        void pembayaranSebagian() {
            Loan loan = loan("1000000.00", "1000000.00", LoanStatus.ACTIVE, TODAY.plusMonths(5));
            when(loanRepository.findById(10)).thenReturn(Optional.of(loan));

            PaymentResponse response = paymentService.create(request("250000.00"));

            assertThat(loan.getRemain()).isEqualByComparingTo("750000.00");
            assertThat(loan.getStatus()).isEqualTo(LoanStatus.ACTIVE);
            assertThat(response.getLoanRemain()).isEqualByComparingTo("750000.00");
        }

        @Test
        @DisplayName("pelunasan tepat menutup pinjaman meski nominalnya jauh di atas 127")
        void pelunasanTepat() {
            Loan loan = loan("1000000.00", "1000000.00", LoanStatus.ACTIVE, TODAY.plusMonths(5));
            when(loanRepository.findById(10)).thenReturn(Optional.of(loan));

            PaymentResponse response = paymentService.create(request("1000000.00"));

            assertThat(loan.getRemain()).isEqualByComparingTo("0.00");
            assertThat(loan.getStatus()).isEqualTo(LoanStatus.COMPLETED);
            assertThat(response.getLoanStatus()).isEqualTo(LoanStatus.COMPLETED);
        }

        @Test
        @DisplayName("pembayaran atas pinjaman lunas ditolak dengan 409")
        void pinjamanLunasDitolak() {
            Loan loan = loan("1000000.00", "0.00", LoanStatus.COMPLETED, TODAY.plusMonths(5));
            when(loanRepository.findById(10)).thenReturn(Optional.of(loan));

            assertThatThrownBy(() -> paymentService.create(request("50000.00")))
                    .isInstanceOf(ResponseStatusException.class)
                    .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
                    .isEqualTo(HttpStatus.CONFLICT);
        }

        @Test
        @DisplayName("pinjaman yang lewat jatuh tempo dan belum lunas ditandai OVERDUE")
        void tunggakanDitandai() {
            Loan loan = loan("1000000.00", "1000000.00", LoanStatus.ACTIVE, TODAY.minusDays(1));
            when(loanRepository.findById(10)).thenReturn(Optional.of(loan));

            paymentService.create(request("100000.00"));

            assertThat(loan.getStatus()).isEqualTo(LoanStatus.OVERDUE);
        }
    }

    @Nested
    @DisplayName("Koreksi pembayaran")
    class Update {

        private UpdatePaymentRequest updateRequest(String amount) {
            return UpdatePaymentRequest.builder()
                    .amount(new BigDecimal(amount))
                    .paymentDate(TODAY)
                    .paymentMethod(PaymentMethod.E_WALLET)
                    .build();
        }

        @Test
        @DisplayName("menaikkan nominal mengurangi sisa sebesar selisihnya")
        void koreksiNaik() {
            Loan loan = loan("1000000.00", "700000.00", LoanStatus.ACTIVE, TODAY.plusMonths(5));
            Payment payment = payment(loan, "300000.00");
            when(paymentRepository.findByIdWithLoan(99)).thenReturn(Optional.of(payment));

            paymentService.update(99, updateRequest("500000.00"));

            assertThat(loan.getRemain()).isEqualByComparingTo("500000.00");
            assertThat(payment.getAmount()).isEqualByComparingTo("500000.00");
        }

        @Test
        @DisplayName("menurunkan nominal mengembalikan sisa, bukan memotongnya lagi")
        void koreksiTurun() {
            Loan loan = loan("1000000.00", "500000.00", LoanStatus.ACTIVE, TODAY.plusMonths(5));
            Payment payment = payment(loan, "500000.00");
            when(paymentRepository.findByIdWithLoan(99)).thenReturn(Optional.of(payment));

            paymentService.update(99, updateRequest("200000.00"));

            // Cacat aslinya memotong lagi menjadi 200000. Yang benar: sisa naik
            // kembali karena nasabah ternyata membayar lebih sedikit.
            assertThat(loan.getRemain()).isEqualByComparingTo("800000.00");
        }

        @Test
        @DisplayName("koreksi yang sah tidak lagi ditolak oleh penjaga yang salah acuan")
        void koreksiSahDiterima() {
            // Pokok 1.000.000, sudah dibayar 600.000, sisa 400.000.
            // Menaikkan pembayaran ini menjadi 900.000 masih di bawah pokok,
            // tetapi versi sebelumnya menolaknya karena membandingkan ke sisa.
            Loan loan = loan("1000000.00", "400000.00", LoanStatus.ACTIVE, TODAY.plusMonths(5));
            Payment payment = payment(loan, "600000.00");
            when(paymentRepository.findByIdWithLoan(99)).thenReturn(Optional.of(payment));

            paymentService.update(99, updateRequest("900000.00"));

            assertThat(loan.getRemain()).isEqualByComparingTo("100000.00");
        }

        @Test
        @DisplayName("koreksi melebihi batas yang tersedia ditolak")
        void koreksiBerlebihDitolak() {
            Loan loan = loan("1000000.00", "400000.00", LoanStatus.ACTIVE, TODAY.plusMonths(5));
            Payment payment = payment(loan, "600000.00");
            when(paymentRepository.findByIdWithLoan(99)).thenReturn(Optional.of(payment));

            assertThatThrownBy(() -> paymentService.update(99, updateRequest("1100000.00")))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("melebihi batas");

            assertThat(loan.getRemain()).isEqualByComparingTo("400000.00");
        }

        @Test
        @DisplayName("pembayaran yang melunasi pinjaman tetap bisa dikoreksi")
        void koreksiPadaPinjamanLunas() {
            Loan loan = loan("1000000.00", "0.00", LoanStatus.COMPLETED, TODAY.plusMonths(5));
            Payment payment = payment(loan, "1000000.00");
            when(paymentRepository.findByIdWithLoan(99)).thenReturn(Optional.of(payment));

            paymentService.update(99, updateRequest("750000.00"));

            assertThat(loan.getRemain()).isEqualByComparingTo("250000.00");
            assertThat(loan.getStatus()).isEqualTo(LoanStatus.ACTIVE);
        }
    }

    @Nested
    @DisplayName("Pembatalan pembayaran")
    class Delete {

        @Test
        @DisplayName("nominalnya dikembalikan ke sisa pinjaman")
        void sisaDikembalikan() {
            Loan loan = loan("1000000.00", "700000.00", LoanStatus.ACTIVE, TODAY.plusMonths(5));
            Payment payment = payment(loan, "300000.00");
            when(paymentRepository.findByIdWithLoan(99)).thenReturn(Optional.of(payment));

            paymentService.delete(99);

            assertThat(loan.getRemain()).isEqualByComparingTo("1000000.00");
            verify(paymentRepository).delete(payment);
        }

        @Test
        @DisplayName("pinjaman yang tadinya lunas terbuka kembali")
        void pinjamanLunasTerbukaKembali() {
            Loan loan = loan("1000000.00", "0.00", LoanStatus.COMPLETED, TODAY.plusMonths(5));
            Payment payment = payment(loan, "1000000.00");
            when(paymentRepository.findByIdWithLoan(99)).thenReturn(Optional.of(payment));

            paymentService.delete(99);

            assertThat(loan.getRemain()).isEqualByComparingTo("1000000.00");
            assertThat(loan.getStatus()).isEqualTo(LoanStatus.ACTIVE);
        }
    }
}
