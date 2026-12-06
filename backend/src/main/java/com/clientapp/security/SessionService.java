package com.clientapp.security;

import com.clientapp.dto.SessionDtos.SessionInfo;
import com.clientapp.exception.NotFoundException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.stereotype.Service;

/**
 * Lists and revokes a user's sessions across devices.
 * Raw session ids are secrets (they are the cookie value), so the API only exposes a SHA-256 handle.
 */
@Service
public class SessionService {

    public static final String USER_AGENT_ATTR = "clientapp.userAgent";

    private final FindByIndexNameSessionRepository<? extends Session> sessions;

    public SessionService(FindByIndexNameSessionRepository<? extends Session> sessions) {
        this.sessions = sessions;
    }

    public List<SessionInfo> list(String principalName, String currentSessionId) {
        Map<String, ? extends Session> found = sessions.findByPrincipalName(principalName);
        return found.values().stream()
                .map(s -> new SessionInfo(handle(s.getId()), s.getCreationTime(), s.getLastAccessedTime(),
                        s.getAttribute(USER_AGENT_ATTR), s.getId().equals(currentSessionId)))
                .sorted(Comparator.comparing(SessionInfo::lastAccessedAt).reversed())
                .toList();
    }

    public void revoke(String principalName, String handle) {
        String sessionId = sessions.findByPrincipalName(principalName).keySet().stream()
                .filter(id -> handle(id).equals(handle))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Session not found"));
        sessions.deleteById(sessionId);
    }

    /** Ends every session for a user, e.g. after deactivation or a role change. */
    public void revokeAll(String principalName) {
        sessions.findByPrincipalName(principalName).keySet().forEach(sessions::deleteById);
    }

    public void revokeAllExcept(String principalName, String keepSessionId) {
        sessions.findByPrincipalName(principalName).keySet().stream()
                .filter(id -> !id.equals(keepSessionId))
                .forEach(sessions::deleteById);
    }

    static String handle(String sessionId) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(sessionId.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest, 0, 16);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
