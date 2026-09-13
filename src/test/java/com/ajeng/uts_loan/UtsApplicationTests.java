package com.ajeng.uts_loan;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import com.ajeng.uts_loan.enums.Role;
import com.ajeng.uts_loan.models.User;
import com.ajeng.uts_loan.repositories.UserRepository;
import com.ajeng.uts_loan.security.JwtService;

/**
 * Memuat seluruh konteks aplikasi: rantai keamanan, penjadwal, springdoc, dan
 * setiap bean service. Kegagalan perakitan yang tidak terlihat saat kompilasi
 * muncul di sini.
 */
@SpringBootTest
@ActiveProfiles("test")
class UtsApplicationTests {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Test
    @DisplayName("konteks aplikasi terbentuk sepenuhnya")
    void contextLoads() {
        assertThat(jwtService).isNotNull();
    }

    @Test
    @DisplayName("akun petugas pertama dibuat dengan sandi ter-BCrypt, bukan teks polos")
    void akunPetugasPertamaDibuat() {
        User officer = userRepository.findByUsernameWithCustomer("officer").orElseThrow();

        assertThat(officer.getRole()).isEqualTo(Role.OFFICER);
        assertThat(officer.isEnabled()).isTrue();
        assertThat(officer.getCustomer()).isNull();
        assertThat(officer.getPasswordHash())
                .startsWith("$2a$")
                .isNotEqualTo("rahasia-pengujian");
        assertThat(passwordEncoder.matches("rahasia-pengujian", officer.getPasswordHash())).isTrue();
    }
}
