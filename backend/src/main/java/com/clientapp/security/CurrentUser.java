package com.clientapp.security;

import com.clientapp.exception.UnauthenticatedException;
import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Reads the authenticated user (and therefore the tenant) from the security context. */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static Optional<AppUserPrincipal> find() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof AppUserPrincipal p) {
            return Optional.of(p);
        }
        return Optional.empty();
    }

    public static AppUserPrincipal get() {
        return find().orElseThrow(UnauthenticatedException::new);
    }

    /** The firm id of the logged-in user. Throws if nobody is logged in. */
    public static Long firmId() {
        return get().getFirmId();
    }
}
