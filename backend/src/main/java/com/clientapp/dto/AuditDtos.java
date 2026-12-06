package com.clientapp.dto;

import com.clientapp.entity.AuditAction;
import com.clientapp.entity.AuditLog;
import java.time.Instant;

public final class AuditDtos {

    private AuditDtos() {
    }

    public record AuditLogResponse(Long id, Long actorUserId, String actorName, String actorEmail, AuditAction action,
                                   String entityType, Long entityId, String entityLabel, String changes,
                                   Instant createdAt) {
        public static AuditLogResponse from(AuditLog a) {
            return new AuditLogResponse(a.getId(), a.getActorUserId(), a.getActorName(), a.getActorEmail(),
                    a.getAction(), a.getEntityType(), a.getEntityId(), a.getEntityLabel(), a.getChanges(),
                    a.getCreatedAt());
        }
    }
}
