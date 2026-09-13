package com.ajeng.uts_loan.services;

import java.time.Clock;
import java.time.LocalDate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ajeng.uts_loan.enums.LoanStatus;
import com.ajeng.uts_loan.repositories.LoanRepository;

/**
 * Penjaga kesegaran status pinjaman.
 *
 * <p>Pada versi sebelumnya status hanya ditulis saat pinjaman dibuat atau
 * disunting, sehingga pinjaman yang lahir sebagai ACTIVE tetap ACTIVE selamanya
 * meski jatuh temponya sudah lewat berbulan-bulan. Dua lapis menutup itu:
 * {@code Loan.recalculateStatus} dipanggil pada setiap perubahan, dan tugas
 * terjadwal di bawah menyapu pinjaman yang jatuh tempo tanpa ada transaksi apa
 * pun yang menyentuhnya.
 */
@Service
public class LoanMaintenanceService {

    private static final Logger log = LoggerFactory.getLogger(LoanMaintenanceService.class);

    private final LoanRepository loanRepository;
    private final Clock clock;

    public LoanMaintenanceService(LoanRepository loanRepository, Clock clock) {
        this.loanRepository = loanRepository;
        this.clock = clock;
    }

    /** Berjalan setiap hari pukul 00:05 waktu server. */
    @Scheduled(cron = "${app.scheduling.overdue-cron:0 5 0 * * *}")
    @Transactional
    public int markOverdueLoans() {
        LocalDate today = LocalDate.now(clock);

        int affected = loanRepository.markOverdue(LoanStatus.OVERDUE, LoanStatus.ACTIVE, today);

        if (affected > 0) {
            log.info("Penandaan tunggakan {}: {} pinjaman dipindahkan ke OVERDUE", today, affected);
        }

        return affected;
    }
}
