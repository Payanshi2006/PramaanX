package com.aicte.smartverify.verification.dto;

import com.aicte.smartverify.verification.entity.VerificationMethod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Request payload to create or update an authorised verification source. */
public record VerificationSourceRequest(
        @NotBlank(message = "Source name is required")
        @Size(max = 150, message = "Source name must not exceed 150 characters")
        String name,

        @NotNull(message = "Source type is required")
        VerificationMethod sourceType,

        @Size(max = 255, message = "Allowed domain must not exceed 255 characters")
        String allowedDomain,

        Boolean active) {
}
