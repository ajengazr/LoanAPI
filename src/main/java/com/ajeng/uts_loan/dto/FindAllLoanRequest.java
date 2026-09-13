package com.ajeng.uts_loan.dto;

import com.ajeng.uts_loan.enums.LoanStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Kriteria pencarian pinjaman. Status kini enum, dicocokkan persis, bukan LIKE. */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class FindAllLoanRequest {

    private Integer customerId;

    private LoanStatus status;

    private String tenor;

    private Integer page;

    private Integer size;
}
