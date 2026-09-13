package com.ajeng.uts_loan.repositories;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.ajeng.uts_loan.dto.PortfolioTotals;
import com.ajeng.uts_loan.enums.CustomerType;
import com.ajeng.uts_loan.enums.LoanStatus;
import com.ajeng.uts_loan.models.Customer;
import com.ajeng.uts_loan.models.Loan;

@Repository
public interface LoanRepository extends JpaRepository<Loan, Integer>, JpaSpecificationExecutor<Loan> {

    boolean existsByCustomer(Customer customer);

    @Query("select l from Loan l join fetch l.customer where l.loanId = :loanId")
    Optional<Loan> findByIdWithCustomer(@Param("loanId") Integer loanId);

    /**
     * Riwayat pinjaman beserta seluruh pembayarannya dalam satu perjalanan ke
     * basis data. Menggantikan iterasi yang memicu satu kueri per pinjaman.
     */
    @Query("""
            select distinct l from Loan l
            left join fetch l.payments
            where l.customer.customerId = :customerId
            order by l.startDate desc
            """)
    List<Loan> findHistoryByCustomerId(@Param("customerId") Integer customerId);

    /** Agregasi dikerjakan basis data. Kedua nilai null bila tidak ada baris. */
    @Query("select new com.ajeng.uts_loan.dto.PortfolioTotals(sum(l.amount - l.remain), sum(l.remain)) from Loan l")
    PortfolioTotals sumPortfolio();

    @Query("""
            select new com.ajeng.uts_loan.dto.PortfolioTotals(sum(l.amount - l.remain), sum(l.remain))
            from Loan l
            where l.customer.customerType = :customerType
            """)
    PortfolioTotals sumPortfolioByCustomerType(@Param("customerType") CustomerType customerType);

    /**
     * Penanda tunggakan harian. Status tetap disimpan agar bisa difilter di
     * basis data, tetapi tidak pernah dibiarkan basi: pinjaman aktif yang sudah
     * melewati jatuh tempo dipindahkan ke OVERDUE oleh penjadwal.
     *
     * <p>Kolom version ikut dinaikkan supaya penguncian optimistis tetap runut.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Loan l
            set l.status = :overdue, l.version = l.version + 1
            where l.status = :active and l.dueDate < :today and l.remain > 0
            """)
    int markOverdue(@Param("overdue") LoanStatus overdue,
            @Param("active") LoanStatus active,
            @Param("today") LocalDate today);
}
