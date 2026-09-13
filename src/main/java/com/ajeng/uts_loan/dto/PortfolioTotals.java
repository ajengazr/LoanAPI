package com.ajeng.uts_loan.dto;

import java.math.BigDecimal;

/**
 * Hasil kueri agregat portofolio.
 *
 * <p>Diisi langsung oleh basis data lewat constructor expression JPQL, bukan
 * dengan memuat seluruh tabel pinjaman ke heap lalu menjumlahkannya di Java
 * seperti implementasi sebelumnya. Kedua field boleh null bila tidak ada baris
 * yang cocok; pemanggil bertanggung jawab menormalkannya ke nol.
 */
public record PortfolioTotals(BigDecimal totalPaid, BigDecimal totalUnpaid) {
}
