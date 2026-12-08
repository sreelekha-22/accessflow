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

    public AccessRequestService(AccessRequestRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public AccessRequestResponse submit(String requesterId, SubmitAccessRequest command) {
        AccessRequest request = AccessRequest.submit(
                requesterId,
                command.targetResource().trim(),
                command.requestedAccessLevel().trim(),
                command.businessJustification().trim());

        return AccessRequestResponse.from(repository.save(request));
    }

    public List<AccessRequestResponse> findMine(String requesterId) {
        return repository.findAllByRequesterIdOrderByCreatedAtDesc(requesterId)
                .stream()
                .map(AccessRequestResponse::from)
                .toList();
    }

    public AccessRequestResponse findMineById(UUID id, String requesterId) {
        return repository.findByIdAndRequesterId(id, requesterId)
                .map(AccessRequestResponse::from)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Access request not found"));
    }
}
