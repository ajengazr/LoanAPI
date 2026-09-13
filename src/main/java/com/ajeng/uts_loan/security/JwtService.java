package com.ajeng.uts_loan.security;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;

/**
 * Penerbit dan pemeriksa token akses.
 *
 * <p>Kunci tanda tangan dibaca dari konfigurasi, tidak pernah dari kode. Bila
 * kunci kosong atau terlalu pendek untuk HS256, aplikasi gagal saat start —
 * lebih baik berhenti di awal daripada berjalan dengan token yang bisa dipalsu.
 */
@Service
public class JwtService {

    private static final int MINIMUM_SECRET_BYTES = 32;

    private final String secret;
    private final Duration ttl;
    private SecretKey signingKey;

    public JwtService(@Value("${app.jwt.secret:}") String secret,
            @Value("${app.jwt.expiration-minutes:120}") long expirationMinutes) {
        this.secret = secret;
        this.ttl = Duration.ofMinutes(expirationMinutes);
    }

    @PostConstruct
    void init() {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("""
                    app.jwt.secret belum diisi. Setel variabel lingkungan APP_JWT_SECRET \
                    dengan string acak minimal 32 karakter, atau jalankan dengan profil dev \
                    (--spring.profiles.active=dev) untuk memakai kunci pengembangan.""");
        }

        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < MINIMUM_SECRET_BYTES) {
            throw new IllegalStateException(
                    "app.jwt.secret terlalu pendek untuk HS256: butuh minimal " + MINIMUM_SECRET_BYTES
                            + " byte, saat ini " + keyBytes.length + ".");
        }

        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateToken(AppUserDetails user) {
        Instant now = Instant.now();

        return Jwts.builder()
                .subject(user.getUsername())
                .claim("role", user.getRole().name())
                .claim("userId", user.getUserId())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(ttl)))
                .signWith(signingKey)
                .compact();
    }

    /**
     * Mengembalikan username bila token sah, atau null bila tidak. Token cacat,
     * kedaluwarsa, atau bertanda tangan salah diperlakukan sama: tidak ada
     * autentikasi, dan alasannya tidak dibocorkan ke klien.
     */
    public String extractUsername(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return claims.getSubject();
        } catch (JwtException | IllegalArgumentException exception) {
            return null;
        }
    }

    public long getExpiresInSeconds() {
        return ttl.toSeconds();
    }
}
