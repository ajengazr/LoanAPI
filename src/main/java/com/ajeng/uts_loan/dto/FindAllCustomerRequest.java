package com.ajeng.uts_loan.dto;

import com.ajeng.uts_loan.enums.CustomerType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Kriteria pencarian nasabah.
 *
 * <p>Objek ini dibangun di controller dari parameter kueri yang sudah tervalidasi,
 * jadi anotasi validasi tidak lagi diletakkan di sini — pada versi sebelumnya
 * anotasi tersebut tidak pernah berpengaruh karena DTO ini tidak pernah
 * dilewatkan ke validator.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class FindAllCustomerRequest {

    private String accountNumber;

    private String customerName;

    private CustomerType customerType;

    private Integer page;

    private Integer size;
}
