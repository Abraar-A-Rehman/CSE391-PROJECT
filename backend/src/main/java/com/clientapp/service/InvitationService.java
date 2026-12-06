package com.clientapp.service;

import com.clientapp.config.AppProperties;
import com.clientapp.dto.InvitationDtos.AcceptInvitationRequest;
import com.clientapp.dto.InvitationDtos.CreateInvitationRequest;
import com.clientapp.dto.InvitationDtos.InvitationCreatedResponse;
import com.clientapp.dto.InvitationDtos.InvitationPreview;
import com.clientapp.dto.InvitationDtos.InvitationResponse;
import com.clientapp.entity.Firm;
import com.clientapp.entity.Invitation;
import com.clientapp.entity.User;
import com.clientapp.exception.ConflictException;
import com.clientapp.exception.GoneException;
import com.clientapp.exception.NotFoundException;
import com.clientapp.repository.FirmRepository;
import com.clientapp.repository.InvitationRepository;
import com.clientapp.repository.UserRepository;
import com.clientapp.security.AppUserPrincipal;
import com.clientapp.security.CurrentUser;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Invitation workflow.
 * The token is 32 random bytes. Only its SHA-256 hash is stored, so a database leak does not
 * expose usable invitation links. Tokens are single-use and expire (default 72 hours).
 */
@Service
public class InvitationService {

    private static final Logger log = LoggerFactory.getLogger(InvitationService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final InvitationRepository invitations;
    private final UserRepository users;
    private final FirmRepository firms;
    private final PasswordEncoder passwordEncoder;
    private final MailService mail;
    private final AppProperties props;

    public InvitationService(InvitationRepository invitations, UserRepository users, FirmRepository firms,
                             PasswordEncoder passwordEncoder, MailService mail, AppProperties props) {
        this.invitations = invitations;
        this.users = users;
        this.firms = firms;
        this.passwordEncoder = passwordEncoder;
        this.mail = mail;
        this.props = props;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<InvitationResponse> listPending() {
        return invitations.findPending(CurrentUser.firmId(), Instant.now()).stream()
                .map(InvitationResponse::from).toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public InvitationCreatedResponse create(CreateInvitationRequest req) {
        AppUserPrincipal me = CurrentUser.get();
        String email = AuthService.normalizeEmail(req.email());
        if (users.existsByEmail(email)) {
            throw new ConflictException("This email already has an account.");
        }
        // Only one open invitation per email per firm: revoke older ones.
        invitations.findOpenForEmail(me.getFirmId(), email).forEach(Invitation::revoke);

        User inviter = users.findByIdAndFirmId(me.getUserId(), me.getFirmId())
                .orElseThrow(() -> new NotFoundException("User not found"));
        String token = newToken();
        Duration validity = props.invitations().validity();
        Invitation invitation = invitations.save(new Invitation(email, req.role(), sha256(token), inviter,
                Instant.now().plus(validity)));

        Firm firm = firms.findById(me.getFirmId()).orElseThrow();
        String acceptUrl = props.baseUrl() + "/accept-invite?token=" + URLEncoder.encode(token, StandardCharsets.UTF_8);
        String body = """
                Hello,

                %s has invited you to join %s on Client Manager as %s.

                Accept the invitation and set your password here:
                %s

                This link expires in %d hours and can be used once.
                If you were not expecting this email, you can ignore it.
                """.formatted(inviter.getFullName(), firm.getName(), req.role().name().toLowerCase(),
                acceptUrl, validity.toHours());
        boolean sent = mail.send(email, "You're invited to join " + firm.getName(), body);
        // The link is only returned to the admin when email is not configured (local development).
        return new InvitationCreatedResponse(InvitationResponse.from(invitation), sent, sent ? null : acceptUrl);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void revoke(Long id) {
        Invitation inv = invitations.findByIdAndFirmId(id, CurrentUser.firmId())
                .filter(Invitation::isPending)
                .orElseThrow(() -> new NotFoundException("Invitation not found."));
        inv.revoke();
    }

    @Transactional(readOnly = true)
    public InvitationPreview preview(String token) {
        Invitation inv = loadUsable(token);
        Firm firm = firms.findById(inv.getFirmId()).orElseThrow();
        return new InvitationPreview(firm.getName(), inv.getEmail(), inv.getRole(), inv.getExpiresAt());
    }

    /** Creates the user in the inviting firm with the invited role. Returns the new user for login. */
    @Transactional
    public AppUserPrincipal accept(AcceptInvitationRequest req) {
        Invitation inv = loadUsable(req.token());
        if (users.existsByEmail(inv.getEmail())) {
            throw new ConflictException("This email already has an account.");
        }
        User user = users.save(new User(inv.getFirmId(), inv.getEmail(),
                passwordEncoder.encode(req.password()), req.fullName().trim(), inv.getRole()));
        inv.markAccepted();
        return AppUserPrincipal.forAuthentication(user);
    }

    /** Daily clean-up of invitations that expired more than 30 days ago. */
    @Scheduled(cron = "0 30 3 * * *")
    @Transactional
    public void purgeOldExpired() {
        int removed = invitations.deleteExpiredBefore(Instant.now().minus(30, ChronoUnit.DAYS));
        if (removed > 0) {
            log.info("Removed {} expired invitations", removed);
        }
    }

    private Invitation loadUsable(String token) {
        Invitation inv = invitations.findByTokenHash(sha256(token))
                .filter(i -> i.getAcceptedAt() == null && i.getRevokedAt() == null)
                .orElseThrow(() -> new NotFoundException("This invitation is invalid or has already been used."));
        if (inv.isExpired()) {
            throw new GoneException("This invitation has expired. Ask your admin to send a new one.");
        }
        return inv;
    }

    private static String newToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
