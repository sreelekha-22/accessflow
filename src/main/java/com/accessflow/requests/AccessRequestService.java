package com.accessflow.requests;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class AccessRequestService {
    private final AccessRequestRepository repository;
    private final AccessRequestAuditRepository auditRepository;

    public AccessRequestService(AccessRequestRepository repository,
                                AccessRequestAuditRepository auditRepository) {
        this.repository = repository;
        this.auditRepository = auditRepository;
    }

    @Transactional
    public AccessRequestResponse submit(String requesterId, SubmitAccessRequest command) {
        AccessRequest request = AccessRequest.submit(requesterId,
                command.targetResource().trim(),
                command.requestedAccessLevel().trim(),
                command.businessJustification().trim());
        AccessRequest saved = repository.save(request);
        record(saved, "SUBMITTED", null, "REQUESTER", null);
        return AccessRequestResponse.from(saved);
    }

    public List<AccessRequestResponse> findMine(String requesterId) {
        return repository.findAllByRequesterIdOrderByCreatedAtDesc(requesterId)
                .stream().map(AccessRequestResponse::from).toList();
    }

    public AccessRequestResponse findMineById(UUID id, String requesterId) {
        return repository.findByIdAndRequesterId(id, requesterId)
                .map(AccessRequestResponse::from)
                .orElseThrow(() -> notFound());
    }

    public List<AccessRequestResponse> findPendingForApproval() {
        return repository.findAllByStatusOrderByCreatedAtAsc(AccessRequestStatus.PENDING_APPROVAL)
                .stream().map(AccessRequestResponse::from).toList();
    }

    public List<AccessRequestResponse> findApprovedForFulfillment() {
        return repository.findAllByStatusOrderByCreatedAtAsc(AccessRequestStatus.APPROVED)
                .stream().map(AccessRequestResponse::from).toList();
    }

    public List<AccessRequestAuditResponse> findAuditHistoryForRequester(UUID id, String requesterId) {
        repository.findByIdAndRequesterId(id, requesterId).orElseThrow(() -> notFound());
        return auditRepository.findAllByRequestIdOrderByOccurredAtAsc(id)
                .stream().map(AccessRequestAuditResponse::from).toList();
    }

    @Transactional
    public AccessRequestResponse approve(UUID id, String approverId) {
        AccessRequest request = findByIdForDecision(id);
        AccessRequestStatus previous = request.getStatus();
        try {
            request.approve(approverId);
        } catch (IllegalStateException e) {
            throw invalidTransition("Only pending requests can be approved or rejected");
        }
        repository.save(request);
        record(request, "APPROVED", previous, "APPROVER", null);
        return AccessRequestResponse.from(request);
    }

    @Transactional
    public AccessRequestResponse reject(UUID id, String approverId, String reason) {
        AccessRequest request = findByIdForDecision(id);
        AccessRequestStatus previous = request.getStatus();
        String normalizedReason = reason.trim();
        try {
            request.reject(approverId, normalizedReason);
        } catch (IllegalStateException e) {
            throw invalidTransition("Only pending requests can be approved or rejected");
        }
        repository.save(request);
        record(request, "REJECTED", previous, "APPROVER", normalizedReason);
        return AccessRequestResponse.from(request);
    }

    @Transactional
    public AccessRequestResponse cancel(UUID id, String requesterId) {
        AccessRequest request = repository.findByIdAndRequesterId(id, requesterId)
                .orElseThrow(() -> notFound());
        AccessRequestStatus previous = request.getStatus();
        try {
            request.cancel(requesterId);
        } catch (IllegalStateException e) {
            throw invalidTransition("Only pending requests can be cancelled");
        }
        repository.save(request);
        record(request, "CANCELLED", previous, "REQUESTER", null);
        return AccessRequestResponse.from(request);
    }

    @Transactional
    public AccessRequestResponse fulfill(UUID id, String fulfillerId) {
        AccessRequest request = findByIdForDecision(id);
        AccessRequestStatus previous = request.getStatus();
        try {
            request.fulfill(fulfillerId);
        } catch (IllegalStateException e) {
            throw invalidTransition("Only approved requests can be fulfilled");
        }
        repository.save(request);
        record(request, "FULFILLED", previous, "IT_FULFILLER", null);
        return AccessRequestResponse.from(request);
    }

    private void record(AccessRequest request, String action, AccessRequestStatus previous,
                        String actorRole, String reason) {
        auditRepository.save(AccessRequestAudit.transition(
                request.getId(), action, previous, request.getStatus(),
                actorIdFor(request, action), actorRole, reason));
    }

    private String actorIdFor(AccessRequest request, String action) {
        return switch (action) {
            case "SUBMITTED", "CANCELLED" -> request.getRequesterId();
            case "APPROVED", "REJECTED" -> request.getReviewedBy();
            case "FULFILLED" -> request.getFulfilledBy();
            default -> throw new IllegalArgumentException("Unsupported audit action: " + action);
        };
    }

    private AccessRequest findByIdForDecision(UUID id) {
        return repository.findById(id).orElseThrow(() -> notFound());
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Access request not found");
    }

    private ResponseStatusException invalidTransition(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
