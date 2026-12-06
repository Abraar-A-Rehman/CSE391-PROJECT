package com.clientapp.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import org.hibernate.annotations.TenantId;

/**
 * Base class for every tenant-owned entity.
 *
 * <p>{@link TenantId} makes Hibernate add {@code firm_id = <current firm>} to every query
 * and fill in the firm on insert. The current firm comes from the authenticated session
 * (see {@code TenantIdentifierResolver}); it is never taken from request data.
 */
@MappedSuperclass
public abstract class TenantOwnedEntity {

    @TenantId
    @Column(name = "firm_id", nullable = false, updatable = false)
    private Long firmId;

    public Long getFirmId() { return firmId; }

    /** Only used where no user is logged in yet (firm registration, invitation acceptance). */
    protected void assignFirm(Long firmId) {
        this.firmId = firmId;
    }
}
