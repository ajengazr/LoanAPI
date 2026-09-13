package com.ajeng.uts_loan.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import com.ajeng.uts_loan.models.Customer;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Integer>, JpaSpecificationExecutor<Customer> {

    Optional<Customer> findByAccountNumber(String accountNumber);

    boolean existsByAccountNumber(String accountNumber);

    /**
     * Dipakai saat update: nomor rekening boleh tetap milik nasabah yang sedang
     * disunting, tetapi tidak boleh bertabrakan dengan nasabah lain.
     */
    boolean existsByAccountNumberAndCustomerIdNot(String accountNumber, Integer customerId);
}
