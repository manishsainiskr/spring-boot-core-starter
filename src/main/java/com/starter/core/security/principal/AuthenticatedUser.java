package com.starter.core.security.principal;

import java.util.Collection;
import java.util.List;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

@Getter
public class AuthenticatedUser implements UserDetails {

    private final String userId;
    private final String sessionId;
    private final String email;
    private final String displayName;
    private final List<String> roles;
    private final List<String> permissions;
    private final String tenantId;
    private final Collection<? extends GrantedAuthority> authorities;

    public AuthenticatedUser(
            String userId,
            String sessionId,
            String email,
            String displayName,
            List<String> roles,
            List<String> permissions,
            String tenantId) {
        this.userId = userId;
        this.sessionId = sessionId;
        this.email = email;
        this.displayName = displayName;
        this.roles = List.copyOf(roles);
        this.permissions = List.copyOf(permissions);
        this.tenantId = tenantId;
        this.authorities = permissions.stream().map(SimpleGrantedAuthority::new).toList();
    }

    @Override
    public String getPassword() {
        return "";
    }

    @Override
    public String getUsername() {
        return userId;
    }
}
