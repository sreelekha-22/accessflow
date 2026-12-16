package com.accessflow.api;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import com.accessflow.requests.AccessRequestAuditResponse;
import com.accessflow.requests.AccessRequestResponse;
import com.accessflow.requests.AccessRequestService;
import com.accessflow.requests.RejectAccessRequest;
import com.accessflow.requests.SubmitAccessRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/requests")
public class AccessRequestController {
    private final AccessRequestService service;

    public AccessRequestController(AccessRequestService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<AccessRequestResponse> submit(
            @Valid @RequestBody SubmitAccessRequest request, Authentication authentication) {
        AccessRequestResponse created = service.submit(authentication.getName(), request);
        return ResponseEntity.created(URI.create("/api/v1/requests/" + created.id())).body(created);
    }

    @GetMapping
    public List<AccessRequestResponse> findMine(Authentication authentication) {
        return service.findMine(authentication.getName());
    }

    @GetMapping("/pending-approval")
    public List<AccessRequestResponse> findPendingForApproval() {
        return service.findPendingForApproval();
    }

    @GetMapping("/fulfillment")
    public List<AccessRequestResponse> findApprovedForFulfillment() {
        return service.findApprovedForFulfillment();
    }

    @GetMapping("/{id}")
    public AccessRequestResponse findMineById(@PathVariable UUID id, Authentication authentication) {
        return service.findMineById(id, authentication.getName());
    }

    @GetMapping("/{id}/audit")
    public List<AccessRequestAuditResponse> findAuditHistory(
            @PathVariable UUID id, Authentication authentication) {
        return service.findAuditHistoryForRequester(id, authentication.getName());
    }

    @PostMapping("/{id}/approve")
    public AccessRequestResponse approve(@PathVariable UUID id, Authentication authentication) {
        return service.approve(id, authentication.getName());
    }

    @PostMapping("/{id}/reject")
    public AccessRequestResponse reject(@PathVariable UUID id,
                                        @Valid @RequestBody RejectAccessRequest request,
                                        Authentication authentication) {
        return service.reject(id, authentication.getName(), request.reason());
    }

    @PostMapping("/{id}/cancel")
    public AccessRequestResponse cancel(@PathVariable UUID id, Authentication authentication) {
        return service.cancel(id, authentication.getName());
    }

    @PostMapping("/{id}/fulfill")
    public AccessRequestResponse fulfill(@PathVariable UUID id, Authentication authentication) {
        return service.fulfill(id, authentication.getName());
    }
}
