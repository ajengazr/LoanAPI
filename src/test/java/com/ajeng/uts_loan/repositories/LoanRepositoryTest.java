package com.ajeng.uts_loan.repositories;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import com.ajeng.uts_loan.dto.PortfolioTotals;
import com.ajeng.uts_loan.enums.CustomerType;
import com.ajeng.uts_loan.enums.LoanStatus;
import com.ajeng.uts_loan.enums.PaymentMethod;
import com.ajeng.uts_loan.models.Customer;
import com.ajeng.uts_loan.models.Loan;
import com.ajeng.uts_loan.models.Payment;

/**
 * Menjalankan setiap kueri JPQL buatan tangan terhadap basis data sungguhan.
 *
 * <p>Kueri agregat, fetch join, dan pembaruan massal tidak diperiksa kompiler:
 * salah ketik di dalamnya baru ketahuan saat dipanggil. Pengujian ini yang
 * memanggilnya.
 */
@DataJpaTest
@ActiveProfiles("test")
class LoanRepositoryTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 9, 13);

    @Autowired
    private LoanRepository loanRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Customer basic;
    private Customer priority;

    @BeforeEach
    void seed() {
        basic = customer("11111111", "Ani Kusuma", CustomerType.BASIC);
        priority = customer("22222222", "Bayu Pratama", CustomerType.PRIORITY);

        // Pokok 1.000.000, sudah dibayar 250.000.
        Loan first = loan(basic, "1000000.00", "750000.00", LoanStatus.ACTIVE, TODAY.plusMonths(3));
        payment(first, "250000.00", TODAY.minusDays(10));

        // Pokok 2.000.000, belum dibayar sama sekali, sudah lewat jatuh tempo.
        loan(priority, "2000000.00", "2000000.00", LoanStatus.ACTIVE, TODAY.minusDays(5));

        entityManager.flush();
        entityManager.clear();
    }

    private Customer customer(String accountNumber, String name, CustomerType type) {
        Customer customer = new Customer();
        customer.setAccountNumber(accountNumber);
        customer.setCustomerName(name);
        customer.setCustomerType(type);
        return entityManager.persist(customer);
    }

    private Loan loan(Customer customer, String amount, String remain, LoanStatus status, LocalDate dueDate) {
        Loan loan = new Loan();
        loan.setCustomer(customer);
        loan.setAmount(new BigDecimal(amount));
        loan.setRemain(new BigDecimal(remain));
        loan.setStartDate(TODAY.minusMonths(3));
        loan.setDueDate(dueDate);
        loan.setTenor("6 bulan");
        loan.setStatus(status);
        return entityManager.persist(loan);
    }

    private void payment(Loan loan, String amount, LocalDate date) {
        Payment payment = new Payment();
        payment.setLoan(loan);
        payment.setAmount(new BigDecimal(amount));
        payment.setPaymentDate(date);
        payment.setPaymentMethod(PaymentMethod.BANK_TRANSFER);
        entityManager.persist(payment);
    }

    @Test
    @DisplayName("sumPortfolio menjumlahkan seluruh pinjaman di basis data")
    void agregasiSeluruhPortofolio() {
        PortfolioTotals totals = loanRepository.sumPortfolio();

        assertThat(totals.totalPaid()).isEqualByComparingTo("250000.00");
        assertThat(totals.totalUnpaid()).isEqualByComparingTo("2750000.00");
    }

    @Test
    @DisplayName("sumPortfolioByCustomerType menyaring menurut jenis nasabah")
    void agregasiPerJenisNasabah() {
        PortfolioTotals totals = loanRepository.sumPortfolioByCustomerType(CustomerType.PRIORITY);

        assertThat(totals.totalPaid()).isEqualByComparingTo("0.00");
        assertThat(totals.totalUnpaid()).isEqualByComparingTo("2000000.00");
    }

    @Test
    @DisplayName("portofolio kosong mengembalikan null, bukan melempar galat")
    void agregasiTanpaBaris() {
        // Pembayaran dihapus lebih dulu; kunci asing memang melarang urutan sebaliknya.
        entityManager.getEntityManager().createQuery("delete from Payment").executeUpdate();
        entityManager.getEntityManager().createQuery("delete from Loan").executeUpdate();
        entityManager.flush();

        PortfolioTotals totals = loanRepository.sumPortfolio();

        assertThat(totals.totalPaid()).isNull();
        assertThat(totals.totalUnpaid()).isNull();
    }

    @Test
    @DisplayName("markOverdue hanya menyentuh pinjaman aktif yang sudah lewat jatuh tempo dan belum lunas")
    void penandaanTunggakan() {
        int affected = loanRepository.markOverdue(LoanStatus.OVERDUE, LoanStatus.ACTIVE, TODAY);

        assertThat(affected).isEqualTo(1);

        List<Loan> loans = loanRepository.findAll();
        assertThat(loans)
                .filteredOn(loan -> loan.getStatus() == LoanStatus.OVERDUE)
                .singleElement()
                .satisfies(loan -> assertThat(loan.getAmount()).isEqualByComparingTo("2000000.00"));
    }

    @Test
    @DisplayName("findHistoryByCustomerId memuat pinjaman beserta pembayarannya dalam satu kueri")
    void riwayatPinjaman() {
        List<Loan> history = loanRepository.findHistoryByCustomerId(basic.getCustomerId());

        assertThat(history).singleElement()
                .satisfies(loan -> assertThat(loan.getPayments()).hasSize(1));
    }

    @Test
    @DisplayName("findByIdWithCustomer mengambil nasabah sekaligus")
    void pinjamanDenganNasabah() {
        Integer loanId = loanRepository.findAll().getFirst().getLoanId();

        assertThat(loanRepository.findByIdWithCustomer(loanId))
                .get()
                .satisfies(loan -> assertThat(loan.getCustomer().getCustomerName()).isNotBlank());
    }

    @Test
    @DisplayName("existsByCustomer mengenali nasabah yang punya pinjaman")
    void keberadaanPinjaman() {
        assertThat(loanRepository.existsByCustomer(priority)).isTrue();
    }
}
