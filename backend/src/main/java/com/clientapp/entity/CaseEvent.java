package com.clientapp.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.Immutable;

/**
 * One entry in a case's history timeline. Append-only, like {@link AuditLog}: Hibernate never
 * updates it and the repository has no update or delete methods.
 */
@Entity
@Immutable
@Table(name = "case_events")
public class CaseEvent extends TenantOwnedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "case_id", nullable = false, updatable = false)
    private Long caseId;

    @Column(name = "actor_user_id", nullable = false, updatable = false)
    private Long actorUserId;

    @Column(name = "actor_name", nullable = false, updatable = false, length = 150)
    private String actorName;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, updatable = false, length = 30)
    private CaseEventType type;

    @Column(updatable = false, columnDefinition = "text")
    private String details;

    @Column(name = "visible_to_client", nullable = false, updatable = false)
    private boolean visibleToClient;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected CaseEvent() {
    }

    public CaseEvent(Long caseId, Long actorUserId, String actorName, CaseEventType type, String details,
                     boolean visibleToClient) {
        this.caseId = caseId;
        this.actorUserId = actorUserId;
        this.actorName = actorName;
        this.type = type;
        this.details = details;
        this.visibleToClient = visibleToClient;
        this.createdAt = Times.now();
    }

    public Long getId() { return id; }
    public Long getCaseId() { return caseId; }
    public Long getActorUserId() { return actorUserId; }
    public String getActorName() { return actorName; }
    public CaseEventType getType() { return type; }
    public String getDetails() { return details; }
    public boolean isVisibleToClient() { return visibleToClient; }
    public Instant getCreatedAt() { return createdAt; }
}
