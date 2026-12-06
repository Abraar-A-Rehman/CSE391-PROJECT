package com.clientapp.controller;

import com.clientapp.dto.AuthDtos.LoginRequest;
import com.clientapp.dto.AuthDtos.MeResponse;
import com.clientapp.dto.AuthDtos.RegisterFirmRequest;
import com.clientapp.dto.SessionDtos.SessionInfo;
import com.clientapp.security.AppUserPrincipal;
import com.clientapp.security.CurrentUser;
import com.clientapp.security.SessionService;
import com.clientapp.security.TenantContext;
import com.clientapp.service.AuthService;
import com.clientapp.service.SessionLoginService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final SessionLoginService sessionLogin;
    private final SessionService sessionService;

    public AuthController(AuthService authService, SessionLoginService sessionLogin, SessionService sessionService) {
        this.authService = authService;
        this.sessionLogin = sessionLogin;
        this.sessionService = sessionService;
    }

    /** Touching the token makes Spring write the XSRF-TOKEN cookie. Call once when the app loads. */
    @GetMapping("/csrf")
    public ResponseEntity<Void> csrf(CsrfToken token) {
        token.getToken();
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/register-firm")
    public ResponseEntity<MeResponse> registerFirm(@Valid @RequestBody RegisterFirmRequest req,
                                                   HttpServletRequest request, HttpServletResponse response) {
        endExistingSession(request);
        AppUserPrincipal admin = authService.registerFirm(req);
        sessionLogin.establish(admin, request, response);
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.me());
    }

    @PostMapping("/login")
    public MeResponse login(@Valid @RequestBody LoginRequest req,
                            HttpServletRequest request, HttpServletResponse response) {
        endExistingSession(request);
        AppUserPrincipal user = authService.authenticate(req);
        sessionLogin.establish(user, request, response);
        return authService.me();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        endExistingSession(request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public MeResponse me() {
        return authService.me();
    }

    @GetMapping("/sessions")
    public List<SessionInfo> sessions(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return sessionService.list(CurrentUser.get().getEmail(), session == null ? null : session.getId());
    }

    @DeleteMapping("/sessions/{handle}")
    public ResponseEntity<Void> revokeSession(@PathVariable String handle) {
        sessionService.revoke(CurrentUser.get().getEmail(), handle);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/sessions/revoke-others")
    public ResponseEntity<Void> revokeOtherSessions(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        sessionService.revokeAllExcept(CurrentUser.get().getEmail(), session == null ? "" : session.getId());
        return ResponseEntity.noContent().build();
    }

    static void endExistingSession(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        TenantContext.clear();
    }
}
