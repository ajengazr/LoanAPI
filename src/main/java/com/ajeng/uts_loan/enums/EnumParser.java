package com.ajeng.uts_loan.enums;

import java.util.Arrays;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * Mengubah teks masukan menjadi konstanta enum dengan pesan galat yang
 * menyebutkan pilihan yang tersedia.
 *
 * <p>Menerima bentuk longgar yang sebelumnya dipakai API lama — spasi dan
 * tanda hubung disamakan dengan garis bawah, huruf besar-kecil diabaikan —
 * sehingga "bank transfer", "Bank-Transfer", dan "BANK_TRANSFER" sama-sama sah.
 */
public final class EnumParser {

    private EnumParser() {
    }

    public static <E extends Enum<E>> E parse(Class<E> type, String value, String fieldName) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String normalized = value.trim().replace('-', '_').replace(' ', '_').toUpperCase();

        return Arrays.stream(type.getEnumConstants())
                .filter(constant -> constant.name().equals(normalized))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        fieldName + " '" + value + "' tidak dikenali. Pilihan: " + pilihan(type)));
    }

    private static <E extends Enum<E>> String pilihan(Class<E> type) {
        return Arrays.stream(type.getEnumConstants())
                .map(Enum::name)
                .collect(Collectors.joining(", "));
    }
}
