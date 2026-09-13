package com.ajeng.uts_loan.models;

import java.util.ArrayList;
import java.util.List;

import com.ajeng.uts_loan.enums.CustomerType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "customer", uniqueConstraints = @UniqueConstraint(name = "uk_customer_account_number", columnNames = "account_number"))
public class Customer {

    @Id
    @Column(name = "customer_id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer customerId;

    /**
     * Nomor rekening, tepat 8 karakter. Keunikan dijaga di dua lapis: constraint
     * basis data di atas, dan pemeriksaan eksplisit di service agar klien
     * menerima 409 yang jelas alih-alih galat integritas mentah.
     */
    @Column(name = "account_number", nullable = false, length = 8)
    private String accountNumber;

    @Column(name = "customer_name", nullable = false, length = 150)
    private String customerName;

    @Column(length = 25)
    private String phone;

    @Column(length = 255)
    private String address;

    @Enumerated(EnumType.STRING)
    @Column(name = "customer_type", nullable = false, length = 20)
    private CustomerType customerType;

    @OneToMany(mappedBy = "customer", fetch = FetchType.LAZY)
    private List<Loan> loans = new ArrayList<>();
}
