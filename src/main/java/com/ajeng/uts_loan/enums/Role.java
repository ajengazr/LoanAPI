package com.ajeng.uts_loan.enums;

/**
 * Peran pemakai API.
 *
 * <p>OFFICER adalah petugas pemberi pinjaman: seluruh operasi tulis dan
 * laporan portofolio. CUSTOMER hanya boleh membaca datanya sendiri, dan
 * identitasnya selalu diambil dari klaim token, tidak pernah dari URL.
 */
public enum Role {
    OFFICER,
    CUSTOMER;

    /** Spring Security mensyaratkan awalan ROLE_ untuk hasRole(). */
    public String authority() {
        return "ROLE_" + name();
    }
}
