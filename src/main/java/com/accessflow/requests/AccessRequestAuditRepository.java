package com.accessflow.requests;

import java.util.List;
import java.util.UUID;

import org.springframework.data.repository.Repository;

public interface AccessRequestAuditRepository extends Repository<AccessRequestAudit, UUID> {
    AccessRequestAudit save(AccessRequestAudit audit);

    List<AccessRequestAudit> findAllByRequestIdOrderByOccurredAtAsc(UUID requestId);
}
