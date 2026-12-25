package com.aicte.smartverify.extraction.dto;

import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Request payload for manually reviewing or correcting extracted document fields.
 */
public record UpdateExtractedDataRequest(
        @Size(max = 180, message = "Institution name must not exceed 180 characters")
        String institutionName,

        @Size(max = 64, message = "Certificate number must not exceed 64 characters")
        String certificateNumber,

        LocalDate issueDate,

        LocalDate expiryDate,

        @Size(max = 300, message = "Address must not exceed 300 characters")
        String address,

        String rawText
) {
}
