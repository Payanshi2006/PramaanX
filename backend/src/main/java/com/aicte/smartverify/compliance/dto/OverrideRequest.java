package com.aicte.smartverify.compliance.dto;

import com.aicte.smartverify.compliance.entity.ComplianceStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Reviewer request to override a manual-review checklist item. */
public record OverrideRequest(
        @NotNull(message = "Target compliance status is required")
        ComplianceStatus status,

        @Size(max = 500, message = "Override comment must not exceed 500 characters")
        String comment) {
}
