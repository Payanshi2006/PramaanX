package com.aicte.smartverify.compliance.dto;

import com.aicte.smartverify.compliance.entity.ComplianceStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Reviewer request to override a manual-review checklist item. */
public record OverrideRequest(
        @NotNull(message = "Target compliance status is required")
        ComplianceStatus status,

        @NotBlank(message = "Override justification comment is required")
        @Size(min = 10, max = 500, message = "Override comment must be between 10 and 500 characters")
        String comment) {
}
