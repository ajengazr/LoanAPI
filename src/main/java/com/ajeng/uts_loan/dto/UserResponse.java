package com.ajeng.uts_loan.dto;

import com.ajeng.uts_loan.enums.Role;
import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Tampilan akun tanpa kredensial. Hash sandi tidak pernah keluar dari service. */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserResponse {

    private Integer userId;

    private String username;

    private Role role;

    private Integer customerId;

    private Boolean enabled;
}
