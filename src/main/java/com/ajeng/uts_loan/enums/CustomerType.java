package com.ajeng.uts_loan.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

/**
 * Jenis nasabah. Menggantikan String bebas yang sebelumnya divalidasi
 * lewat rantai equalsIgnoreCase di dalam service.
 */
public enum CustomerType {
    BASIC,
    PRIORITY;

    @JsonCreator
    public static CustomerType from(String value) {
        return EnumParser.parse(CustomerType.class, value, "customerType");
    }
}
