package com.ajeng.uts_loan.controllers;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.ajeng.uts_loan.dto.LoanHistoryResponse;
import com.ajeng.uts_loan.dto.WebResponse;
import com.ajeng.uts_loan.security.AppUserDetails;
import com.ajeng.uts_loan.services.LoanService;

/**
 * Data milik pemegang token itu sendiri.
 *
 * <p>Inilah pengganti endpoint riwayat pinjaman lama yang menerima nomor
 * rekening lewat URL. Nomor rekening 8 digit punya ruang tebakan yang kecil,
 * sehingga siapa pun bisa menyapunya untuk memanen data nasabah lain. Di sini
 * identitas hanya datang dari klaim token, dan tidak ada parameter apa pun yang
 * bisa dipakai klien untuk menunjuk nasabah selain dirinya.
 */
@RestController
@RequestMapping("/api/v1/me")
public class MeController {

    private final LoanService loanService;

    public MeController(LoanService loanService) {
        this.loanService = loanService;
    }

    @GetMapping("/loans")
    public WebResponse<List<LoanHistoryResponse>> myLoans(@AuthenticationPrincipal AppUserDetails principal) {
        Integer customerId = principal.getCustomerId();

        if (customerId == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Akun ini tidak tertaut ke data nasabah mana pun");
        }

        return WebResponse.ok("Riwayat pinjaman berhasil dimuat", loanService.loanHistory(customerId));
    }
}
