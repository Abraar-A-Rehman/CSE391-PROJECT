package com.clientapp.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "users")
public class User extends TenantOwnedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 254)
    private String email;

    /** BCrypt hash. Never mapped to any DTO. */
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "failed_login_count", nullable = false)
    private int failedLoginCount;

    /** Only for CLIENT users: the client record this portal login belongs to. */
    @Column(name = "client_id", updatable = false)
    private Long clientId;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected User() {
    }

    public User(Long firmId, String email, String passwordHash, String fullName, Role role) {
        assignFirm(firmId);
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
        this.createdAt = Times.now();
        this.updatedAt = this.createdAt;
    }

    /** A client-portal login, linked to one client of the firm. */
    public static User clientPortalUser(Long firmId, String email, String passwordHash, String fullName, Long clientId) {
        User user = new User(firmId, email, passwordHash, fullName, Role.CLIENT);
        user.clientId = clientId;
        return user;
    }

    @PreUpdate
    void touch() {
        this.updatedAt = Times.now();
    }

    public void recordFailedLogin(int maxAttempts, java.time.Duration lockout) {
        failedLoginCount++;
        if (failedLoginCount >= maxAttempts) {
            lockedUntil = Times.now().plus(lockout);
            failedLoginCount = 0;
        }
    }

    public void recordSuccessfulLogin() {
        failedLoginCount = 0;
        lockedUntil = null;
    }

    public boolean isLocked() {
        return lockedUntil != null && lockedUntil.isAfter(Times.now());
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getFullName() { return fullName; }
    public Role getRole() { return role; }
    public Long getClientId() { return clientId; }
    public boolean isEnabled() { return enabled; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getLockedUntil() { return lockedUntil; }

    public void setRole(Role role) { this.role = role; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
}
