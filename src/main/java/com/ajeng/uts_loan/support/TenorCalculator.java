package com.ajeng.uts_loan.support;

import java.time.LocalDate;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * Menghitung tanggal jatuh tempo dari tenor bergaya "6 bulan".
 *
 * <p>Pola yang sama dipakai sebagai anotasi Pattern pada DTO, sehingga masukan
 * cacat ditolak sebagai 400 di batas masuk. Pemeriksaan di sini adalah lapis
 * kedua: service tetap aman dipanggil langsung, misalnya dari pengujian, dan
 * Integer.parseInt tidak pernah lagi bisa melempar galat tak tertangani.
 */
public final class TenorCalculator {

    public static final String PATTERN = "^\\s*([1-9][0-9]{0,2})\\s+(hari|minggu|bulan|tahun)\\s*$";

    private static final Pattern TENOR = Pattern.compile(PATTERN, Pattern.CASE_INSENSITIVE);

    private TenorCalculator() {
    }

    public static LocalDate dueDateFrom(LocalDate startDate, String tenor) {
        if (startDate == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "startDate wajib diisi");
        }
        if (tenor == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tenor wajib diisi");
        }

        Matcher matcher = TENOR.matcher(tenor);
        if (!matcher.matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Format tenor tidak valid: '" + tenor
                            + "'. Gunakan angka 1-999 diikuti satuan hari, minggu, bulan, atau tahun. Contoh: 6 bulan");
        }

        // Pola membatasi ke 1-999, jadi parseInt di sini tidak bisa gagal.
        int value = Integer.parseInt(matcher.group(1));

        return switch (matcher.group(2).toLowerCase(Locale.ROOT)) {
            case "hari" -> startDate.plusDays(value);
            case "minggu" -> startDate.plusWeeks(value);
            case "bulan" -> startDate.plusMonths(value);
            default -> startDate.plusYears(value);
        };
    }

    /** Bentuk tersimpan yang seragam, sehingga pencarian tenor konsisten. */
    public static String normalize(String tenor) {
        Matcher matcher = TENOR.matcher(tenor);
        if (!matcher.matches()) {
            return tenor;
        }
        return matcher.group(1) + " " + matcher.group(2).toLowerCase(Locale.ROOT);
    }
}
