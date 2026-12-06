package com.clientapp.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.web.filter.OncePerRequestFilter;

/** Copies the signed-in user's firm id into {@link TenantContext} for the duration of the request. */
public class TenantContextFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            TenantContext.set(CurrentUser.find().map(AppUserPrincipal::getFirmId).orElse(null));
            chain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }
}
