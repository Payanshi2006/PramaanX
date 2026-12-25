package com.aicte.smartverify.compliance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

/**
 * What the compliance engine needs to know about one uploaded document.
 * Passed in by the caller until the Document module (M2) is merged.
 */
public record DocumentSnapshot(
        @NotNull @Positive Long documentId,
        @NotBlank String documentType,
        LocalDate expiryDate,
        boolean expiryExpected) {

    /** A null rule type means "any document". */
    public boolean isOfType(String type) {
        return type == null || (documentType != null
                && documentType.trim().replaceAll("\\s+", "_").equalsIgnoreCase(type));
    }
}
