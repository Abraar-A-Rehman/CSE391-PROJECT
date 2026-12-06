package com.clientapp.service;

import com.clientapp.security.AppUserPrincipal;
import com.clientapp.security.SessionService;
import com.clientapp.security.TenantContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;

/** Puts an authenticated user into a fresh server-side session (stored in MySQL by Spring Session). */
@Service
public class SessionLoginService {

    private final SecurityContextRepository securityContextRepository;

    public SessionLoginService(SecurityContextRepository securityContextRepository) {
        this.securityContextRepository = securityContextRepository;
    }

    public void establish(AppUserPrincipal principal, HttpServletRequest request, HttpServletResponse response) {
        AppUserPrincipal stored = principal.withoutCredentials();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(stored, null, stored.getAuthorities()));
        SecurityContextHolder.setContext(context);
        TenantContext.set(stored.getFirmId());

        // Session fixation protection: never reuse a session id that existed before login.
        HttpSession existing = request.getSession(false);
        if (existing != null) {
            request.changeSessionId();
        }
        HttpSession session = request.getSession(true);
        String userAgent = request.getHeader(HttpHeaders.USER_AGENT);
        if (userAgent != null) {
            session.setAttribute(SessionService.USER_AGENT_ATTR, userAgent.length() > 300 ? userAgent.substring(0, 300) : userAgent);
        }
        securityContextRepository.saveContext(context, request, response);
    }
}
