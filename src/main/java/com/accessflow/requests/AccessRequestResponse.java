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
                request.getCreatedAt(),
                request.getUpdatedAt());
    }
}
