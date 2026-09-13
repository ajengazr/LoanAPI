package com.ajeng.uts_loan.models;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.ajeng.uts_loan.enums.LoanStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "loan")
public class Loan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "loan_id")
    private Integer loanId;

    /** Pokok pinjaman. BigDecimal, bukan Integer: nominal rupiah melampaui batas int. */
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    /** Sisa yang belum dibayar. Selalu berada di antara nol dan amount. */
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal remain;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(nullable = false, length = 30)
    private String tenor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LoanStatus status;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", referencedColumnName = "customer_id", nullable = false)
    private Customer customer;

    @OneToMany(mappedBy = "loan", fetch = FetchType.LAZY)
    private List<Payment> payments = new ArrayList<>();

    /**
     * Penguncian optimistis. Dua pembayaran yang tiba bersamaan tidak lagi bisa
     * saling menimpa diam-diam: penulis kedua ditolak Hibernate dan dipetakan
     * menjadi 409 Conflict.
     */
    @Version
    @Column(nullable = false)
    private Long version;

    /** Jumlah yang sudah dibayar. Diturunkan, tidak pernah disimpan. */
    public BigDecimal paidAmount() {
        return amount.subtract(remain);
    }

    /**
     * Satu-satunya tempat status ditentukan. Dipanggil setiap kali remain atau
     * dueDate berubah, dan oleh penjadwal harian, sehingga status tidak pernah
     * basi seperti pada implementasi sebelumnya.
     */
    public void recalculateStatus(LocalDate today) {
        if (remain.signum() <= 0) {
            this.status = LoanStatus.COMPLETED;
        } else if (dueDate.isBefore(today)) {
            this.status = LoanStatus.OVERDUE;
        } else {
            this.status = LoanStatus.ACTIVE;
        }
    }
}
