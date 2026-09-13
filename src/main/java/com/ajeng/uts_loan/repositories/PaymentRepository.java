package com.ajeng.uts_loan.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.ajeng.uts_loan.models.Loan;
import com.ajeng.uts_loan.models.Payment;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Integer>, JpaSpecificationExecutor<Payment> {

    boolean existsByLoan(Loan loan);

    /**
     * Memuat pembayaran bersama pinjamannya. Setiap koreksi pembayaran perlu
     * menyentuh loan.remain, jadi keduanya selalu diambil sekaligus.
     */
    @Query("select p from Payment p join fetch p.loan where p.paymentId = :paymentId")
    Optional<Payment> findByIdWithLoan(@Param("paymentId") Integer paymentId);
}
