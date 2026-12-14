package com.clientapp.service;

import com.clientapp.dto.AuditDtos.AuditLogResponse;
import com.clientapp.dto.PageResponse;
import com.clientapp.entity.AuditAction;
import com.clientapp.entity.AuditLog;
import com.clientapp.entity.Client;
import com.clientapp.entity.ClientCase;
import com.clientapp.repository.AuditLogRepository;
import com.clientapp.security.AppUserPrincipal;
import com.clientapp.security.CurrentUser;
import java.time.Instant;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
public class AuditService {

    private final AuditLogRepository auditLogs;
    private final JsonMapper jsonMapper;

    public AuditService(AuditLogRepository auditLogs, JsonMapper jsonMapper) {
        this.auditLogs = auditLogs;
        this.jsonMapper = jsonMapper;
    }

    /**
     * Records a client action. MANDATORY propagation: must run inside the caller's transaction,
     * so the change and its audit record are committed (or rolled back) together.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordClientAction(AuditAction action, Client client, Map<String, Object> changes) {
        AppUserPrincipal actor = CurrentUser.get();
        String changesJson = changes == null || changes.isEmpty() ? null : jsonMapper.writeValueAsString(changes);
        auditLogs.save(new AuditLog(actor.getUserId(), actor.getFullName(), actor.getEmail(), action,
                "CLIENT", client.getId(), client.getName(), changesJson));
    }

    /** Records a case action (same rules as client actions: inside the caller's transaction). */
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordCaseAction(AuditAction action, ClientCase c, Map<String, Object> changes) {
        AppUserPrincipal actor = CurrentUser.get();
        String changesJson = changes == null || changes.isEmpty() ? null : jsonMapper.writeValueAsString(changes);
        String label = c.getReference() + " " + c.getTitle();
        if (label.length() > 150) {
            label = label.substring(0, 150);
        }
        auditLogs.save(new AuditLog(actor.getUserId(), actor.getFullName(), actor.getEmail(), action,
                "CASE", c.getId(), label, changesJson));
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> search(AuditAction action, String entityType, Long entityId,
                                                 Instant from, Instant to, int page, int size) {
        return PageResponse.of(
                auditLogs.search(CurrentUser.firmId(), action, entityType, entityId, from, to,
                        PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100))),
                AuditLogResponse::from);
    }
}
