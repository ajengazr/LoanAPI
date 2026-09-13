package com.ajeng.uts_loan.configuration;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.ajeng.uts_loan.dto.WebResponse;
import com.ajeng.uts_loan.security.JwtAuthenticationFilter;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Aturan akses API.
 *
 * <p>Bentuknya sengaja deny-by-default: apa pun yang tidak disebutkan di sini
 * menuntut token yang sah. Pembagian kewenangan per peran ditulis dekat dengan
 * endpointnya lewat {@code @PreAuthorize}, bukan terpusat di sini, supaya
 * aturan dan kode yang dijaganya tidak mudah berpisah.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfiguration {

    private static final String[] SWAGGER_PATHS = {
            "/", "/swagger-ui.html", "/swagger-ui/**", "/api-docs", "/api-docs/**", "/v3/api-docs/**"
    };

    private final boolean swaggerPublic;

    public SecurityConfiguration(@Value("${app.swagger.public:false}") boolean swaggerPublic) {
        this.swaggerPublic = swaggerPublic;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtAuthenticationFilter jwtAuthenticationFilter,
            ObjectMapper objectMapper) throws Exception {

        http
                // API tanpa state dan tanpa cookie sesi, jadi CSRF tidak berlaku.
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers("/api/v1/auth/login").permitAll();

                    if (swaggerPublic) {
                        auth.requestMatchers(SWAGGER_PATHS).permitAll();
                    }

                    auth.anyRequest().authenticated();
                })
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint((request, response, exception) -> write(response, objectMapper,
                                HttpStatus.UNAUTHORIZED, "Token tidak ada atau tidak sah."))
                        .accessDeniedHandler((request, response, exception) -> write(response, objectMapper,
                                HttpStatus.FORBIDDEN, "Peran Anda tidak berwenang atas operasi ini.")))
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /** Menjaga galat keamanan tetap berbentuk WebResponse, sama seperti galat lain. */
    private static void write(HttpServletResponse response, ObjectMapper objectMapper, HttpStatus status,
            String message) throws IOException {

        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        objectMapper.writeValue(response.getWriter(), WebResponse.<String>builder()
                .success(false)
                .errors(message)
                .build());
    }
}
