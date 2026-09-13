package com.ajeng.uts_loan.services;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ajeng.uts_loan.dto.LoginRequest;
import com.ajeng.uts_loan.dto.LoginResponse;
import com.ajeng.uts_loan.dto.RegisterUserRequest;
import com.ajeng.uts_loan.dto.UserResponse;
import com.ajeng.uts_loan.enums.Role;
import com.ajeng.uts_loan.models.Customer;
import com.ajeng.uts_loan.models.User;
import com.ajeng.uts_loan.repositories.CustomerRepository;
import com.ajeng.uts_loan.repositories.UserRepository;
import com.ajeng.uts_loan.security.AppUserDetails;
import com.ajeng.uts_loan.security.JwtService;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(AuthenticationManager authenticationManager, UserRepository userRepository,
            CustomerRepository customerRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /**
     * Menukar kredensial dengan token akses.
     *
     * <p>Username salah dan sandi salah menghasilkan pesan yang sama persis,
     * supaya API tidak bisa dipakai untuk menebak akun mana yang ada.
     */
    public LoginResponse login(LoginRequest request) {
        Authentication authentication;

        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));
        } catch (DisabledException exception) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Akun ini dinonaktifkan");
        } catch (AuthenticationException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Username atau password salah");
        }

        AppUserDetails principal = (AppUserDetails) authentication.getPrincipal();

        return LoginResponse.builder()
                .token(jwtService.generateToken(principal))
                .expiresInSeconds(jwtService.getExpiresInSeconds())
                .username(principal.getUsername())
                .role(principal.getRole())
                .customerId(principal.getCustomerId())
                .build();
    }

    /**
     * Pembuatan akun oleh petugas.
     *
     * <p>Akun berperan CUSTOMER harus tertaut ke satu nasabah, dan satu nasabah
     * hanya boleh punya satu akun — tautan inilah yang nanti menentukan data
     * siapa yang boleh dibaca lewat endpoint /me.
     */
    @Transactional
    public UserResponse register(RegisterUserRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Username " + request.getUsername() + " sudah dipakai");
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole(request.getRole());
        user.setEnabled(true);

        if (request.getRole() == Role.CUSTOMER) {
            if (request.getCustomerId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "customerId wajib diisi untuk akun berperan CUSTOMER");
            }

            Customer customer = customerRepository.findById(request.getCustomerId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Nasabah dengan id " + request.getCustomerId() + " tidak ditemukan"));

            if (userRepository.existsByCustomer(customer)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Nasabah ini sudah memiliki akun");
            }

            user.setCustomer(customer);
        } else if (request.getCustomerId() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "customerId hanya berlaku untuk akun berperan CUSTOMER");
        }

        return toUserResponse(userRepository.save(user));
    }

    private UserResponse toUserResponse(User user) {
        return UserResponse.builder()
                .userId(user.getUserId())
                .username(user.getUsername())
                .role(user.getRole())
                .customerId(user.getCustomer() == null ? null : user.getCustomer().getCustomerId())
                .enabled(user.isEnabled())
                .build();
    }
}
