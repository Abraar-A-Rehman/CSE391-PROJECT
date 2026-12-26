package com.clientapp.service;

import com.clientapp.dto.AuthDtos.ClientSummary;
import com.clientapp.dto.AuthDtos.FirmSummary;
import com.clientapp.dto.AuthDtos.LoginRequest;
import com.clientapp.dto.AuthDtos.MeResponse;
import com.clientapp.dto.AuthDtos.RegisterFirmRequest;
import com.clientapp.entity.Firm;
import com.clientapp.entity.Role;
import com.clientapp.entity.User;
import com.clientapp.exception.ConflictException;
import com.clientapp.exception.TooManyAttemptsException;
import com.clientapp.exception.UnauthenticatedException;
import com.clientapp.repository.ClientRepository;
import com.clientapp.repository.FirmRepository;
import com.clientapp.repository.UserRepository;
import com.clientapp.security.AppUserPrincipal;
import com.clientapp.security.CurrentUser;
import java.util.Locale;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final FirmRepository firms;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final LoginAttemptService loginAttempts;
    private final ClientRepository clients;

    public AuthService(FirmRepository firms, UserRepository users, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, LoginAttemptService loginAttempts,
                       ClientRepository clients) {
        this.firms = firms;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.loginAttempts = loginAttempts;
        this.clients = clients;
    }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /** Creates a new firm and its first user, who is always an ADMIN of that firm. */
    @Transactional
    public AppUserPrincipal registerFirm(RegisterFirmRequest req) {
        String email = normalizeEmail(req.email());
        if (users.existsByEmail(email)) {
            throw new ConflictException("An account with this email already exists.");
        }
        Firm firm = firms.save(new Firm(req.firmName().trim()));
        User admin = users.save(new User(firm.getId(), email, passwordEncoder.encode(req.password()),
                req.fullName().trim(), Role.ADMIN));
        return AppUserPrincipal.forAuthentication(admin);
    }

    /** Verifies credentials. Error messages never reveal whether the email exists. */
    public AppUserPrincipal authenticate(LoginRequest req) {
        String email = normalizeEmail(req.email());
        if (loginAttempts.isLocked(email)) {
            throw new TooManyAttemptsException("Too many failed sign-in attempts. Try again in a few minutes.");
        }
        try {
            Authentication auth = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(email, req.password()));
            AppUserPrincipal principal = (AppUserPrincipal) auth.getPrincipal();
            loginAttempts.recordSuccess(principal.getUserId());
            return principal;
        } catch (LockedException e) {
            throw new TooManyAttemptsException("Too many failed sign-in attempts. Try again in a few minutes.");
        } catch (AuthenticationException e) {
            loginAttempts.recordFailure(email);
            throw new UnauthenticatedException("Invalid email or password.");
        }
    }

    /** Re-reads the user from the database so a disabled account is rejected immediately. */
    @Transactional(readOnly = true)
    public MeResponse me() {
        AppUserPrincipal p = CurrentUser.get();
        User user = users.findByIdAndFirmId(p.getUserId(), p.getFirmId())
                .filter(User::isEnabled)
                .orElseThrow(() -> new UnauthenticatedException("Your account is no longer active."));
        Firm firm = firms.findById(user.getFirmId()).orElseThrow(UnauthenticatedException::new);
        ClientSummary client = user.getClientId() == null ? null
                : clients.findByIdAndFirmId(user.getClientId(), user.getFirmId())
                        .map(c -> new ClientSummary(c.getId(), c.getName())).orElse(null);
        return new MeResponse(user.getId(), user.getEmail(), user.getFullName(), user.getRole(),
                new FirmSummary(firm.getId(), firm.getName()), client);
    }
}
