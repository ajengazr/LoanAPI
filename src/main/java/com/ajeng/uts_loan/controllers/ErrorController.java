package com.ajeng.uts_loan.controllers;

import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.ajeng.uts_loan.dto.WebResponse;

import jakarta.validation.ConstraintViolationException;

/**
 * Pemetaan galat ke bentuk WebResponse yang seragam.
 *
 * <p>Versi sebelumnya hanya menangani dua jenis galat; sisanya menembus ke
 * penangan bawaan Spring, membalas badan respons berbentuk lain dan membocorkan
 * detail internal. Di sini setiap jalur keluar galat ditutup, ditutup oleh satu
 * penangan cadangan yang mencatat penyebabnya ke log tetapi tidak pernah
 * mengirimkannya ke klien.
 */
@ControllerAdvice
public class ErrorController {

    private static final Logger log = LoggerFactory.getLogger(ErrorController.class);

    /** Pelanggaran batasan pada parameter kueri, misalnya page negatif. */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<WebResponse<String>> constraintViolation(ConstraintViolationException exception) {
        String message = exception.getConstraintViolations().stream()
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .collect(Collectors.joining("; "));

        return build(HttpStatus.BAD_REQUEST, message);
    }

    /** Pelanggaran validasi pada badan permintaan ber-anotasi Valid. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<WebResponse<String>> notValid(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));

        return build(HttpStatus.BAD_REQUEST, message.isEmpty() ? "Data permintaan tidak valid" : message);
    }

    /** JSON rusak, tipe field salah, atau format tanggal tidak terbaca. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<WebResponse<String>> notReadable(HttpMessageNotReadableException exception) {
        Throwable cause = exception.getMostSpecificCause();

        // Enum yang tidak dikenali dilempar sebagai ResponseStatusException dari
        // EnumParser; pesannya sudah ramah, jadi diteruskan apa adanya.
        if (cause instanceof ResponseStatusException responseStatusException) {
            return build(HttpStatus.valueOf(responseStatusException.getStatusCode().value()),
                    responseStatusException.getReason());
        }

        return build(HttpStatus.BAD_REQUEST,
                "Badan permintaan tidak dapat dibaca. Pastikan JSON valid dan tipe setiap field sesuai.");
    }

    /** Path variable atau parameter kueri bertipe salah, misalnya id bukan angka. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<WebResponse<String>> typeMismatch(MethodArgumentTypeMismatchException exception) {
        Throwable cause = exception.getMostSpecificCause();

        if (cause instanceof ResponseStatusException responseStatusException) {
            return build(HttpStatus.valueOf(responseStatusException.getStatusCode().value()),
                    responseStatusException.getReason());
        }

        return build(HttpStatus.BAD_REQUEST,
                "Nilai '" + exception.getValue() + "' tidak sesuai untuk parameter " + exception.getName());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<WebResponse<String>> missingParameter(MissingServletRequestParameterException exception) {
        return build(HttpStatus.BAD_REQUEST, "Parameter " + exception.getParameterName() + " wajib diisi");
    }

    /**
     * Tabrakan constraint basis data yang lolos pemeriksaan di service, misalnya
     * dua permintaan bersamaan mendaftarkan nomor rekening yang sama.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<WebResponse<String>> dataIntegrity(DataIntegrityViolationException exception) {
        log.warn("Pelanggaran integritas data", exception);
        return build(HttpStatus.CONFLICT,
                "Operasi bertabrakan dengan data yang sudah ada atau melanggar keterkaitan antar data.");
    }

    /** Dua transaksi menyentuh pinjaman yang sama; penulis kedua diminta mengulang. */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<WebResponse<String>> optimisticLocking(OptimisticLockingFailureException exception) {
        return build(HttpStatus.CONFLICT,
                "Data ini baru saja diubah oleh proses lain. Muat ulang dan ulangi operasinya.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<WebResponse<String>> accessDenied(AccessDeniedException exception) {
        return build(HttpStatus.FORBIDDEN, "Peran Anda tidak berwenang atas operasi ini.");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<WebResponse<String>> methodNotSupported(HttpRequestMethodNotSupportedException exception) {
        return build(HttpStatus.METHOD_NOT_ALLOWED,
                "Metode " + exception.getMethod() + " tidak tersedia untuk alamat ini.");
    }

    @ExceptionHandler({ NoHandlerFoundException.class, NoResourceFoundException.class })
    public ResponseEntity<WebResponse<String>> notFound(Exception exception) {
        return build(HttpStatus.NOT_FOUND, "Alamat yang diminta tidak tersedia.");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<WebResponse<String>> apiException(ResponseStatusException exception) {
        return build(HttpStatus.valueOf(exception.getStatusCode().value()), exception.getReason());
    }

    /**
     * Penangan cadangan. Apa pun yang sampai ke sini adalah cacat yang belum
     * dipetakan: penyebabnya dicatat lengkap ke log, sementara klien hanya
     * menerima keterangan umum.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<WebResponse<String>> unexpected(Exception exception) {
        log.error("Galat tak tertangani", exception);
        return build(HttpStatus.INTERNAL_SERVER_ERROR,
                "Terjadi kesalahan pada server. Silakan coba lagi atau hubungi administrator.");
    }

    private ResponseEntity<WebResponse<String>> build(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(WebResponse.error(message));
    }
}
