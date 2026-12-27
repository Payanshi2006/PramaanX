package com.aicte.smartverify.verification.dto;

import com.aicte.smartverify.verification.entity.VerificationMethod;
import com.aicte.smartverify.verification.entity.VerificationSource;

import java.time.Instant;

/** Authorised verification source returned by the source registry API. */
public record VerificationSourceResponse(
        Long id,
        String name,
        VerificationMethod sourceType,
        String allowedDomain,
        boolean active,
        Instant createdAt,
        Instant updatedAt) {

    public static VerificationSourceResponse from(VerificationSource source) {
        return new VerificationSourceResponse(
                source.getId(),
                source.getName(),
                source.getSourceType(),
                source.getAllowedDomain(),
                source.isActive(),
                source.getCreatedAt(),
                source.getUpdatedAt());
    }
}
