package com.ajeng.uts_loan.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

/** Kanal pembayaran yang diterima. */
public enum PaymentMethod {
    CREDIT_CARD,
    BANK_TRANSFER,
    E_WALLET;

    @JsonCreator
    public static PaymentMethod from(String value) {
        return EnumParser.parse(PaymentMethod.class, value, "paymentMethod");
    }
}
