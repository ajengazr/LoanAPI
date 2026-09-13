package com.ajeng.uts_loan.support;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Penyeragaman skala nilai uang.
 *
 * <p>Kolomnya DECIMAL(19,2), jadi setiap nilai yang masuk dibulatkan ke dua
 * angka desimal lebih dulu. Tanpa ini, 100 dan 100.00 adalah dua BigDecimal
 * yang tidak sama menurut equals meski nilainya identik — sumber cacat yang
 * halus pada perbandingan pelunasan.
 */
public final class Money {

    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);

    private Money() {
    }

    public static BigDecimal normalize(BigDecimal value) {
        return value == null ? null : value.setScale(2, RoundingMode.HALF_UP);
    }

    /** Mengembalikan nol bila kueri agregat tidak menemukan satu baris pun. */
    public static BigDecimal orZero(BigDecimal value) {
        return value == null ? ZERO : normalize(value);
    }
}
