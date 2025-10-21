package com.ajeng.uts_loan.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import com.ajeng.uts_loan.models.Customer;
import com.ajeng.uts_loan.models.Loan;

@Repository
public interface LoanRepository extends JpaRepository<Loan, Integer>,JpaSpecificationExecutor<Loan>{
    List<Loan> findAllByCustomerIn(List<Customer> customer);
    List<Loan> findAllByCustomer(Customer customer);

}
