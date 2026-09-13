package com.ajeng.uts_loan.dto;

import com.ajeng.uts_loan.enums.Role;
import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LoginResponse {

    private String token;

    @Builder.Default
    private String tokenType = "Bearer";

    private Long expiresInSeconds;

    private String username;

    private Role role;

    /** Hanya terisi untuk akun berperan CUSTOMER. */
    private Integer customerId;
}
