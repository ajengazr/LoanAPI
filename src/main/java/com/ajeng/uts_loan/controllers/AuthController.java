package com.ajeng.uts_loan.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ajeng.uts_loan.dto.LoginRequest;
import com.ajeng.uts_loan.dto.LoginResponse;
import com.ajeng.uts_loan.dto.RegisterUserRequest;
import com.ajeng.uts_loan.dto.UserResponse;
import com.ajeng.uts_loan.dto.WebResponse;
import com.ajeng.uts_loan.security.AppUserDetails;
import com.ajeng.uts_loan.services.AuthService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** Satu-satunya endpoint yang terbuka tanpa token. */
    @PostMapping("/login")
    public WebResponse<LoginResponse> login(@RequestBody @Valid LoginRequest request) {
        return WebResponse.ok("Login berhasil", authService.login(request));
    }

    /** Pembuatan akun hanya oleh petugas. Tidak ada pendaftaran mandiri. */
    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('OFFICER')")
    public WebResponse<UserResponse> register(@RequestBody @Valid RegisterUserRequest request) {
        return WebResponse.ok("Akun berhasil dibuat", authService.register(request));
    }

    /** Memastikan token yang dipegang klien masih sah dan milik siapa. */
    @GetMapping("/me")
    public WebResponse<UserResponse> me(@AuthenticationPrincipal AppUserDetails principal) {
        return WebResponse.ok("Data akun berhasil dimuat", UserResponse.builder()
                .userId(principal.getUserId())
                .username(principal.getUsername())
                .role(principal.getRole())
                .customerId(principal.getCustomerId())
                .enabled(principal.isEnabled())
                .build());
    }
}
