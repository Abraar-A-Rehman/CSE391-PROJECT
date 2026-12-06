package com.clientapp.security;

/**
 * Holds the current request's firm id in a ThreadLocal.
 *
 * <p>Why not read the SecurityContext directly in Hibernate's tenant resolver? Loading the
 * SecurityContext reads the session from MySQL, which itself opens a Hibernate session, which
 * would ask for the tenant again (infinite recursion). So {@link TenantContextFilter} copies the
 * firm id here once per request, after the session has been loaded.
 */
public final class TenantContext {

    private static final ThreadLocal<Long> CURRENT = new ThreadLocal<>();

    private TenantContext() {
    }

    public static Long get() {
        return CURRENT.get();
    }

    public static void set(Long firmId) {
        CURRENT.set(firmId);
    }

    public static void clear() {
        CURRENT.remove();
    }
}
