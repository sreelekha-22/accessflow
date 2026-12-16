package com.accessflow.requests;

import java.time.Instant;
import java.util.UUID;

public record AccessRequestResponse(
        UUID id,
        String requesterId,
        String targetResource,
        String requestedAccessLevel,
        String businessJustification,
        AccessRequestStatus status,
        String reviewedBy,
        Instant reviewedAt,
        String rejectionReason,
        String fulfilledBy,
        Instant fulfilledAt,
        Instant createdAt,
        Instant updatedAt) {

    static AccessRequestResponse from(AccessRequest request) {
        return new AccessRequestResponse(
                request.getId(),
                request.getRequesterId(),
                request.getTargetResource(),
                request.getRequestedAccessLevel(),
                request.getBusinessJustification(),
                request.getStatus(),
                request.getReviewedBy(),
                request.getReviewedAt(),
                request.getRejectionReason(),
                request.getFulfilledBy(),
                request.getFulfilledAt(),
                request.getCreatedAt(),
                request.getUpdatedAt());
    }
}
