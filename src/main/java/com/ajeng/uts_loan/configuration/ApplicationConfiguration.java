package com.ajeng.uts_loan.configuration;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class ApplicationConfiguration {

    /**
     * Waktu sebagai dependensi, bukan pemanggilan statis.
     *
     * <p>Perhitungan tunggakan bergantung pada "hari ini", dan dengan Clock yang
     * disuntikkan, perilaku itu bisa diuji pada tanggal mana pun tanpa menunggu
     * kalender.
     */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
