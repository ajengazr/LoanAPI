package com.ajeng.uts_loan.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.web.server.ResponseStatusException;

class TenorCalculatorTest {

    private static final LocalDate START = LocalDate.of(2026, 1, 31);

    @ParameterizedTest(name = "{0} menghasilkan {1}")
    @CsvSource({
            "10 hari,   2026-02-10",
            "2 minggu,  2026-02-14",
            "1 bulan,   2026-02-28",
            "12 bulan,  2027-01-31",
            "2 tahun,   2028-01-31"
    })
    @DisplayName("setiap satuan tenor menggeser tanggal jatuh tempo dengan benar")
    void satuanTenor(String tenor, LocalDate expected) {
        assertThat(TenorCalculator.dueDateFrom(START, tenor)).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "enam bulan",
            "6bulan",
            "6 dekade",
            "-3 bulan",
            "0 bulan",
            "6 bulan lagi",
            "",
            "   "
    })
    @DisplayName("tenor cacat dibalas 400, bukan menembus menjadi 500")
    void tenorCacatDitolak(String tenor) {
        assertThatThrownBy(() -> TenorCalculator.dueDateFrom(START, tenor))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Format tenor tidak valid");
    }

    @Test
    @DisplayName("huruf besar-kecil dan spasi berlebih diterima lalu diseragamkan")
    void bentukLonggarDiterima() {
        assertThat(TenorCalculator.dueDateFrom(START, "  6   BULAN ")).isEqualTo(LocalDate.of(2026, 7, 31));
        assertThat(TenorCalculator.normalize("  6   BULAN ")).isEqualTo("6 bulan");
    }

    @Test
    @DisplayName("tenor null ditolak dengan pesan yang jelas")
    void tenorNullDitolak() {
        assertThatThrownBy(() -> TenorCalculator.dueDateFrom(START, null))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("tenor wajib diisi");
    }
}
