package com.accessflow.requests;

import java.time.Instant;
import java.util.UUID;

public record AccessRequestAuditResponse(
        UUID id,
        UUID requestId,
        String action,
        String previousStatus,
        String newStatus,
        String actorId,
        String actorRole,
        String reason,
        Instant occurredAt) {

    static AccessRequestAuditResponse from(AccessRequestAudit audit) {
        return new AccessRequestAuditResponse(
                audit.getId(), audit.getRequestId(), audit.getAction(),
                audit.getPreviousStatus(), audit.getNewStatus(),
                audit.getActorId(), audit.getActorRole(),
                audit.getReason(), audit.getOccurredAt());
    }
}
