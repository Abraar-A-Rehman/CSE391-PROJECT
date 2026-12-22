package com.clientapp.security;

import com.clientapp.entity.Role;
import com.clientapp.entity.User;
import java.io.Serial;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * The authenticated user, stored in the server-side session.
 * Holds the firm (tenant) id: this is the ONLY source of tenant identity for a request.
 * Serializable because Spring Session JDBC stores it in MySQL.
 */
public final class AppUserPrincipal implements UserDetails {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long userId;
    private final Long firmId;
    private final String email;
    private final String fullName;
    private final Role role;
    private final String passwordHash;
    private final boolean enabled;
    private final boolean locked;
    /** Only set for CLIENT users: the one client record they may see. */
    private final Long clientId;

    private AppUserPrincipal(Long userId, Long firmId, String email, String fullName, Role role,
                             String passwordHash, boolean enabled, boolean locked, Long clientId) {
        this.userId = userId;
        this.firmId = firmId;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
        this.passwordHash = passwordHash;
        this.enabled = enabled;
        this.locked = locked;
        this.clientId = clientId;
    }

    /** Used during login only; carries the hash so Spring can verify the password. */
    public static AppUserPrincipal forAuthentication(User user) {
        return new AppUserPrincipal(user.getId(), user.getFirmId(), user.getEmail(), user.getFullName(),
                user.getRole(), user.getPasswordHash(), user.isEnabled(), user.isLocked(), user.getClientId());
    }

    /** Copy without the password hash, which is what gets stored in the session. */
    public AppUserPrincipal withoutCredentials() {
        return new AppUserPrincipal(userId, firmId, email, fullName, role, null, enabled, locked, clientId);
    }

    public Long getUserId() { return userId; }
    public Long getFirmId() { return firmId; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public Role getRole() { return role; }
    public Long getClientId() { return clientId; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() { return passwordHash; }

    /** Principal name = email. Spring Session indexes sessions by it (used to revoke sessions). */
    @Override
    public String getUsername() { return email; }

    @Override
    public boolean isAccountNonLocked() { return !locked; }

    @Override
    public boolean isEnabled() { return enabled; }
}
