package com.accessflow.api;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import com.accessflow.requests.AccessRequestResponse;
import com.accessflow.requests.AccessRequestService;
import com.accessflow.requests.SubmitAccessRequest;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/requests")
public class AccessRequestController {

    private final AccessRequestService service;

    public AccessRequestController(AccessRequestService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<AccessRequestResponse> submit(
            @Valid @RequestBody SubmitAccessRequest request,
            Authentication authentication) {
        AccessRequestResponse created = service.submit(authentication.getName(), request);
        return ResponseEntity
                .created(URI.create("/api/v1/requests/" + created.id()))
                .body(created);
    }

    @GetMapping
    public List<AccessRequestResponse> findMine(Authentication authentication) {
        return service.findMine(authentication.getName());
    }

    @GetMapping("/{id}")
    public AccessRequestResponse findMineById(
            @PathVariable UUID id,
            Authentication authentication) {
        return service.findMineById(id, authentication.getName());
    }
}
