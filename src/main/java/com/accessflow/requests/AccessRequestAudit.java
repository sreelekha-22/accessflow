package com.accessflow.requests;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "access_request_audit")
public class AccessRequestAudit {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "request_id", nullable = false, updatable = false)
    private UUID requestId;

    @Column(nullable = false, length = 40, updatable = false)
    private String action;

    @Column(name = "previous_status", length = 40, updatable = false)
    private String previousStatus;

    @Column(name = "new_status", nullable = false, length = 40, updatable = false)
    private String newStatus;

    @Column(name = "actor_id", nullable = false, length = 200, updatable = false)
    private String actorId;

    @Column(name = "actor_role", nullable = false, length = 40, updatable = false)
    private String actorRole;

    @Column(length = 500, updatable = false)
    private String reason;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    protected AccessRequestAudit() {
    }

    private AccessRequestAudit(UUID requestId, String action, String previousStatus,
                               String newStatus, String actorId, String actorRole, String reason) {
        this.requestId = requestId;
        this.action = action;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.actorId = actorId;
        this.actorRole = actorRole;
        this.reason = reason;
    }

    public static AccessRequestAudit transition(UUID requestId, String action,
                                                AccessRequestStatus previousStatus,
                                                AccessRequestStatus newStatus,
                                                String actorId, String actorRole, String reason) {
        return new AccessRequestAudit(requestId, action,
                previousStatus == null ? null : previousStatus.name(),
                newStatus.name(), actorId, actorRole, reason);
    }

    @PrePersist
    void setOccurredAt() {
        if (occurredAt == null) {
            occurredAt = Instant.now();
        }
    }

    public UUID getId() { return id; }
    public UUID getRequestId() { return requestId; }
    public String getAction() { return action; }
    public String getPreviousStatus() { return previousStatus; }
    public String getNewStatus() { return newStatus; }
    public String getActorId() { return actorId; }
    public String getActorRole() { return actorRole; }
    public String getReason() { return reason; }
    public Instant getOccurredAt() { return occurredAt; }
}
