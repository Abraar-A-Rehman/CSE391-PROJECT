package com.clientapp.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.LocalDate;

/**
 * A case (matter) that a firm works on for one client. Named ClientCase because "case" is a
 * Java keyword. Cases are archived, never deleted, so their history is always kept.
 */
@Entity
@Table(name = "cases")
public class ClientCase extends TenantOwnedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Human-readable unique id within the firm, e.g. CASE-2026-0001. Set by the server, never changes. */
    @Column(nullable = false, updatable = false, length = 20)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false, updatable = false)
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_type_id", nullable = false)
    private CaseType caseType;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CaseStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to")
    private User assignedTo;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "archived_at")
    private Instant archivedAt;

    /** True when the case was archived automatically because its client was archived. */
    @Column(name = "archived_with_client", nullable = false)
    private boolean archivedWithClient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false, updatable = false)
    private User createdBy;

    @Version
    @Column(nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ClientCase() {
    }

    public ClientCase(String reference, Client client, User createdBy) {
        this.reference = reference;
        this.client = client;
        this.createdBy = createdBy;
        this.createdAt = Times.now();
        this.updatedAt = this.createdAt;
    }

    @PreUpdate
    void touch() {
        this.updatedAt = Times.now();
    }

    public void archive(boolean withClient) {
        this.archivedAt = Times.now();
        this.archivedWithClient = withClient;
    }

    public void restore() {
        this.archivedAt = null;
        this.archivedWithClient = false;
    }

    public Long getId() { return id; }
    public String getReference() { return reference; }
    public Client getClient() { return client; }
    public CaseType getCaseType() { return caseType; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public CaseStatus getStatus() { return status; }
    public User getAssignedTo() { return assignedTo; }
    public LocalDate getDueDate() { return dueDate; }
    public Instant getArchivedAt() { return archivedAt; }
    public boolean isArchived() { return archivedAt != null; }
    public boolean isArchivedWithClient() { return archivedWithClient; }
    public User getCreatedBy() { return createdBy; }
    public long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setCaseType(CaseType caseType) { this.caseType = caseType; }
    public void setTitle(String title) { this.title = title; }
    public void setDescription(String description) { this.description = description; }
    public void setStatus(CaseStatus status) { this.status = status; }
    public void setAssignedTo(User assignedTo) { this.assignedTo = assignedTo; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
}
