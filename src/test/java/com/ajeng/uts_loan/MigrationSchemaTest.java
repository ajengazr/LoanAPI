package com.ajeng.uts_loan;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

/**
 * Menjalankan migrasi Flyway sungguhan, lalu meminta Hibernate memvalidasi
 * hasilnya terhadap entitas.
 *
 * <p>Pengujian lain membangun skema dari entitas, sehingga tidak pernah
 * menyentuh isi berkas migrasi. Yang ini sebaliknya: berkas migrasi yang
 * membangun skema, dan ddl-auto=validate yang menolak start bila ada kolom
 * yang tidak cocok. Basisnya H2 dalam mode MySQL, bukan MySQL sungguhan, jadi
 * yang dijamin adalah kecocokan struktur, bukan setiap kekhasan MySQL.
 */
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:migrasi;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1",
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class MigrationSchemaTest {

    @Test
    @DisplayName("skema hasil migrasi lolos validasi Hibernate")
    void skemaMigrasiCocokDenganEntitas() {
        // Kegagalan apa pun terjadi saat konteks dibangun.
    }
}
