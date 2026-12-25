package com.aicte.smartverify.extraction.dto;

import com.aicte.smartverify.extraction.entity.ExtractedData;
import com.aicte.smartverify.extraction.entity.ExtractionMethod;
import com.aicte.smartverify.extraction.entity.ExtractionStatus;

import java.time.Instant;
import java.time.LocalDate;

public record ExtractedDataResponse(
        Long id,
        Long documentId,
        ExtractionMethod extractionMethod,
        ExtractionStatus extractionStatus,
        Integer pageCount,
        String rawText,
        String originalRawText,
        String institutionName,
        String certificateNumber,
        LocalDate issueDate,
        LocalDate expiryDate,
        String address,
        Double confidenceScore,
        boolean lowConfidence,
        boolean manuallyEdited,
        String editedBy,
        Instant editedAt,
        String unreadableReason,
        boolean readable,
        String errorMessage,
        Instant extractedAt
) {
    public static ExtractedDataResponse from(ExtractedData data) {
        return new ExtractedDataResponse(
                data.getId(),
                data.getDocumentId(),
                data.getExtractionMethod(),
                data.getExtractionStatus(),
                data.getPageCount(),
                data.getRawText(),
                data.getOriginalRawText(),
                data.getInstitutionName(),
                data.getCertificateNumber(),
                data.getIssueDate(),
                data.getExpiryDate(),
                data.getAddress(),
                data.getConfidenceScore(),
                data.isLowConfidence(),
                data.isManuallyEdited(),
                data.getEditedBy(),
                data.getEditedAt(),
                data.getUnreadableReason(),
                data.isReadable(),
                data.getErrorMessage(),
                data.getExtractedAt()
        );
    }
}
