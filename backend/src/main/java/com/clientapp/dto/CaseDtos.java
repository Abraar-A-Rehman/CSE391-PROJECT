package com.clientapp.dto;

import com.clientapp.entity.CaseEvent;
import com.clientapp.entity.CaseEventType;
import com.clientapp.entity.CaseStatus;
import com.clientapp.entity.ClientCase;
import com.clientapp.entity.User;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;

public final class CaseDtos {

    private CaseDtos() {
    }

    /**
     * Create payload. No reference, firmId, createdBy or timestamps: the server sets those.
     * status is optional (defaults to OPEN).
     */
    public record CreateCaseRequest(
            @NotNull Long clientId,
            @NotNull Long caseTypeId,
            @NotBlank @Size(max = 200) String title,
            @Size(max = 10000) String description,
            CaseStatus status,
            Long assignedToId,
            LocalDate dueDate) { }

    /** Update payload. The client of a case cannot be changed (create a new case instead). */
    public record UpdateCaseRequest(
            @NotNull Long caseTypeId,
            @NotBlank @Size(max = 200) String title,
            @Size(max = 10000) String description,
            @NotNull CaseStatus status,
            Long assignedToId,
            LocalDate dueDate,
            @NotNull Long version) { }

    public record ChangeStatusRequest(@NotNull CaseStatus status) { }

    /** A note on the case timeline. visibleToClient=false (the default) keeps it internal to staff. */
    public record CaseNoteRequest(@NotBlank @Size(max = 5000) String body, Boolean visibleToClient) { }

    public record Ref(Long id, String name) { }

    public record CaseResponse(Long id, String reference, String title, String description, CaseStatus status,
                               String statusLabel, int progress, Ref caseType, Ref client, Ref assignedTo,
                               LocalDate dueDate, boolean archived, Instant archivedAt, String createdBy,
                               long version, Instant createdAt, Instant updatedAt) {
        public static CaseResponse from(ClientCase k) {
            User a = k.getAssignedTo();
            return new CaseResponse(k.getId(), k.getReference(), k.getTitle(), k.getDescription(), k.getStatus(),
                    k.getStatus().label(), k.getStatus().progressPercent(),
                    new Ref(k.getCaseType().getId(), k.getCaseType().getName()),
                    new Ref(k.getClient().getId(), k.getClient().getName()),
                    a == null ? null : new Ref(a.getId(), a.getFullName()),
                    k.getDueDate(), k.isArchived(), k.getArchivedAt(), k.getCreatedBy().getFullName(),
                    k.getVersion(), k.getCreatedAt(), k.getUpdatedAt());
        }
    }

    public record CaseEventResponse(Long id, CaseEventType type, String actorName, String details,
                                    boolean visibleToClient, Instant createdAt) {
        public static CaseEventResponse from(CaseEvent e) {
            return new CaseEventResponse(e.getId(), e.getType(), e.getActorName(), e.getDetails(),
                    e.isVisibleToClient(), e.getCreatedAt());
        }
    }

    /** A staff member who can be assigned to a case. */
    public record AssigneeResponse(Long id, String fullName) { }
}
