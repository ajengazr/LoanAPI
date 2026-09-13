package com.ajeng.uts_loan.configuration;

import java.security.SecureRandom;
import java.util.Base64;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.ajeng.uts_loan.enums.Role;
import com.ajeng.uts_loan.models.User;
import com.ajeng.uts_loan.repositories.UserRepository;

/**
 * Menyiapkan satu akun petugas pertama pada basis data yang masih kosong.
 *
 * <p>Tanpa ini, API yang sudah tertutup rapat tidak bisa dimasuki siapa pun.
 * Sandinya diambil dari konfigurasi; bila tidak disetel, sandi acak dibuat dan
 * dicetak sekali ke log. Yang sengaja tidak dilakukan: menanamkan hash sandi
 * bawaan ke dalam migrasi, karena sandi yang sama akan ikut ter-commit dan
 * berlaku di setiap pemasangan.
 */
@Component
public class BootstrapOfficerInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapOfficerInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String configuredPassword;

    public BootstrapOfficerInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap.officer-username:officer}") String username,
            @Value("${app.bootstrap.officer-password:}") String configuredPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.username = username;
        this.configuredPassword = configuredPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            return;
        }

        boolean generated = configuredPassword == null || configuredPassword.isBlank();
        String password = generated ? randomPassword() : configuredPassword;

        User officer = new User();
        officer.setUsername(username);
        officer.setPasswordHash(passwordEncoder.encode(password));
        officer.setRole(Role.OFFICER);
        officer.setEnabled(true);
        userRepository.save(officer);

        if (generated) {
            log.warn("""
                    ====================================================================
                    Akun petugas pertama dibuat: username '{}'
                    Password sementara: {}
                    Password ini hanya ditampilkan sekali. Segera buat akun baru dan
                    nonaktifkan akun ini, atau setel APP_BOOTSTRAP_OFFICER_PASSWORD.
                    ====================================================================""", username, password);
        } else {
            log.info("Akun petugas pertama dibuat: username '{}' dengan password dari konfigurasi.", username);
        }
    }

    private String randomPassword() {
        byte[] bytes = new byte[18];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
