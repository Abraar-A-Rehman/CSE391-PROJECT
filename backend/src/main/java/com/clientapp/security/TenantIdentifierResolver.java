package com.clientapp.security;

import java.util.Map;
import org.hibernate.cfg.AvailableSettings;
import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.stereotype.Component;

/**
 * Tells Hibernate which firm the current request belongs to (read from {@link TenantContext}).
 *
 * <p>Hibernate uses this for every entity that has {@code @TenantId}: it adds
 * {@code where firm_id = ?} to queries and sets {@code firm_id} on insert.
 *
 * <p>When no user is logged in (public endpoints: firm registration, login, invitation
 * acceptance, scheduled jobs), the "system" tenant is returned. Those code paths look
 * records up by globally unique values (email, token hash) and set the firm explicitly.
 */
@Component
public class TenantIdentifierResolver implements CurrentTenantIdentifierResolver<Long>, HibernatePropertiesCustomizer {

    /** Used only for unauthenticated, system-level work. Never a real firm id (ids start at 1). */
    public static final Long SYSTEM_TENANT = 0L;

    @Override
    public Long resolveCurrentTenantIdentifier() {
        Long firmId = TenantContext.get();
        return firmId != null ? firmId : SYSTEM_TENANT;
    }

    @Override
    public boolean validateExistingCurrentSessions() {
        return false;
    }

    @Override
    public boolean isRoot(Long tenantId) {
        return SYSTEM_TENANT.equals(tenantId);
    }

    @Override
    public void customize(Map<String, Object> hibernateProperties) {
        hibernateProperties.put(AvailableSettings.MULTI_TENANT_IDENTIFIER_RESOLVER, this);
    }
}
