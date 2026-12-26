package com.clientapp.dto;

import com.clientapp.entity.CaseEvent;
import com.clientapp.entity.CaseEventType;
import com.clientapp.entity.CaseStatus;
import com.clientapp.entity.ClientCase;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * What a CLIENT (portal) user may see. Deliberately smaller than the staff DTOs: no internal
 * notes, no description edits history, no version numbers, no other clients.
 */
public final class PortalDtos {

    private PortalDtos() {
    }

    public record PortalCase(Long id, String reference, String title, String description, String caseType,
                             CaseStatus status, String statusLabel, int progress, String contactName,
                             LocalDate dueDate, Instant createdAt, Instant updatedAt) {
        public static PortalCase from(ClientCase k) {
            return new PortalCase(k.getId(), k.getReference(), k.getTitle(), k.getDescription(),
                    k.getCaseType().getName(), k.getStatus(), k.getStatus().label(),
                    k.getStatus().progressPercent(),
                    k.getAssignedTo() == null ? null : k.getAssignedTo().getFullName(),
                    k.getDueDate(), k.getCreatedAt(), k.getUpdatedAt());
        }
    }

    public record PortalEvent(Long id, CaseEventType type, String actorName, String details, Instant createdAt) {
        public static PortalEvent from(CaseEvent e) {
            return new PortalEvent(e.getId(), e.getType(), e.getActorName(), e.getDetails(), e.getCreatedAt());
        }
    }

    public record PortalCaseDetail(PortalCase caseInfo, List<PortalEvent> history) { }
}
