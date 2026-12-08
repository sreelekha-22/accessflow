package com.accessflow.requests;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "access_requests")
public class AccessRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "requester_id", nullable = false, length = 200)
    private String requesterId;

    @Column(name = "target_resource", nullable = false, length = 120)
    private String targetResource;

    @Column(name = "requested_access_level", nullable = false, length = 80)
    private String requestedAccessLevel;

    @Column(name = "business_justification", nullable = false, length = 1000)
    private String businessJustification;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private AccessRequestStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private long version;

    protected AccessRequest() {
    }

    private AccessRequest(
            String requesterId,
            String targetResource,
            String requestedAccessLevel,
            String businessJustification) {
        this.requesterId = requesterId;
        this.targetResource = targetResource;
        this.requestedAccessLevel = requestedAccessLevel;
        this.businessJustification = businessJustification;
        this.status = AccessRequestStatus.PENDING_APPROVAL;
    }

    public static AccessRequest submit(
            String requesterId,
            String targetResource,
            String requestedAccessLevel,
            String businessJustification) {
        return new AccessRequest(
                requesterId,
                targetResource,
                requestedAccessLevel,
                businessJustification);
    }

    @PrePersist
    void setCreationTimestamps() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public String getRequesterId() {
        return requesterId;
    }

    public String getTargetResource() {
        return targetResource;
    }

    public String getRequestedAccessLevel() {
        return requestedAccessLevel;
    }

    public String getBusinessJustification() {
        return businessJustification;
    }

    public AccessRequestStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public long getVersion() {
        return version;
    }
}
