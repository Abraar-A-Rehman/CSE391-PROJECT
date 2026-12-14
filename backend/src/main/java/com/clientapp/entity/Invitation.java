package com.clientapp.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "invitations")
public class Invitation extends TenantOwnedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 254)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    /** SHA-256 hex of the token. The raw token is only ever in the email. */
    @Column(name = "token_hash", nullable = false, length = 64, columnDefinition = "char(64)")
    private String tokenHash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invited_by", nullable = false)
    private User invitedBy;

    /** Only for CLIENT invitations: the client record the new portal login will be linked to. */
    @Column(name = "client_id", updatable = false)
    private Long clientId;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "accepted_at")
    private Instant acceptedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Invitation() {
    }

    public Invitation(String email, Role role, String tokenHash, User invitedBy, Instant expiresAt) {
        this.email = email;
        this.role = role;
        this.tokenHash = tokenHash;
        this.invitedBy = invitedBy;
        this.expiresAt = expiresAt;
        this.createdAt = Times.now();
    }

    public static Invitation forClientPortal(String email, Long clientId, String tokenHash, User invitedBy,
                                             Instant expiresAt) {
        Invitation inv = new Invitation(email, Role.CLIENT, tokenHash, invitedBy, expiresAt);
        inv.clientId = clientId;
        return inv;
    }

    public boolean isPending() {
        return acceptedAt == null && revokedAt == null && expiresAt.isAfter(Times.now());
    }

    public boolean isExpired() {
        return acceptedAt == null && revokedAt == null && !expiresAt.isAfter(Times.now());
    }

    public void markAccepted() { this.acceptedAt = Times.now(); }
    public void revoke() { this.revokedAt = Times.now(); }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public Role getRole() { return role; }
    public Long getClientId() { return clientId; }
    public User getInvitedBy() { return invitedBy; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getAcceptedAt() { return acceptedAt; }
    public Instant getRevokedAt() { return revokedAt; }
    public Instant getCreatedAt() { return createdAt; }
}
