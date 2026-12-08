package com.accessflow.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SubmitAccessRequest(
        @NotBlank(message = "Target resource is required")
        @Size(max = 120, message = "Target resource must be at most 120 characters")
        String targetResource,

        @NotBlank(message = "Requested access level is required")
        @Size(max = 80, message = "Requested access level must be at most 80 characters")
        String requestedAccessLevel,

        @NotBlank(message = "Business justification is required")
        @Size(max = 1000, message = "Business justification must be at most 1000 characters")
        String businessJustification) {
}
