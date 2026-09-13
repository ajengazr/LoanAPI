package com.ajeng.uts_loan.security;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.ajeng.uts_loan.enums.Role;
import com.ajeng.uts_loan.models.User;

import lombok.Getter;

/**
 * Principal yang tersimpan di SecurityContext sepanjang satu permintaan.
 *
 * <p>Membawa customerId hasil penautan akun, dan itulah sumber identitas yang
 * dipakai endpoint /me. Nomor rekening dari URL tidak pernah lagi dipercaya
 * sebagai penentu kepemilikan data.
 */
@Getter
public class AppUserDetails implements UserDetails {

    private final Integer userId;
    private final String username;
    private final String passwordHash;
    private final Role role;
    private final Integer customerId;
    private final boolean enabled;

    public AppUserDetails(User user) {
        this.userId = user.getUserId();
        this.username = user.getUsername();
        this.passwordHash = user.getPasswordHash();
        this.role = user.getRole();
        this.customerId = user.getCustomer() == null ? null : user.getCustomer().getCustomerId();
        this.enabled = user.isEnabled();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(role.authority()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}
