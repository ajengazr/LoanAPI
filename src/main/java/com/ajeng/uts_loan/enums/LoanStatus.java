package com.ajeng.uts_loan.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

/**
 * Status pinjaman. Tidak pernah ditetapkan langsung oleh klien — selalu
 * diturunkan dari sisa pinjaman dan tanggal jatuh tempo lewat
 * {@code Loan#recalculateStatus()}.
 */
public enum LoanStatus {
    ACTIVE,
    OVERDUE,
    COMPLETED;

    @JsonCreator
    public static LoanStatus from(String value) {
        return EnumParser.parse(LoanStatus.class, value, "status");
    }
}
