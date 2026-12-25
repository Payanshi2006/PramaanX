package com.aicte.smartverify.extraction.dto;

import com.aicte.smartverify.document.entity.Document;
import com.aicte.smartverify.document.entity.DocumentStatus;
import com.aicte.smartverify.extraction.entity.ExtractedData;
import com.aicte.smartverify.extraction.entity.ExtractionStatus;

import java.time.Instant;

/**
 * Lightweight processing status response for polling document upload and extraction progress.
 */
public record DocumentProcessingStatusDto(
        Long documentId,
        Long applicationId,
        DocumentStatus status,
        Integer currentVersion,
        ExtractionStatus extractionStatus,
        boolean readable,
        boolean lowConfidence,
        Double confidenceScore,
        String errorMessage,
        Instant extractedAt
) {
    public static DocumentProcessingStatusDto from(Document document, ExtractedData latest) {
        return new DocumentProcessingStatusDto(
                document.getId(),
                document.getApplicationId(),
                document.getStatus(),
                document.getCurrentVersion(),
                latest != null ? latest.getExtractionStatus() : ExtractionStatus.PENDING,
                latest != null && latest.isReadable(),
                latest != null && latest.isLowConfidence(),
                latest != null ? latest.getConfidenceScore() : null,
                latest != null ? latest.getErrorMessage() : null,
                latest != null ? latest.getExtractedAt() : null
        );
    }
}
