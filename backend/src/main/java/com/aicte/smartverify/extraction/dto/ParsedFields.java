package com.aicte.smartverify.extraction.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Structured key fields parsed from raw document text along with confidence metadata.
 */
public record ParsedFields(
        String institutionName,
        String certificateNumber,
        LocalDate issueDate,
        LocalDate expiryDate,
        String address,
        double confidenceScore,
        boolean lowConfidence,
        List<String> warnings
) {
    public ParsedFields {
        warnings = warnings == null ? List.of() : List.copyOf(warnings);
    }

    public static ParsedFields empty(String warning) {
        return new ParsedFields(null, null, null, null, null, 0.0, true,
                warning == null || warning.isBlank() ? List.of() : List.of(warning));
    }
}
