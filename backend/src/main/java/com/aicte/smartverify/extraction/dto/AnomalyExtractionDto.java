package com.aicte.smartverify.extraction.dto;

import com.aicte.smartverify.document.entity.Document;
import com.aicte.smartverify.extraction.entity.ExtractedData;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HexFormat;

/**
 * Clean, immutable projection of extracted document fields tailored for M3's
 * cross-document anomaly analyzer and duplicate checker.
 */
public record AnomalyExtractionDto(
        Long documentId,
        Long documentVersionId,
        Long applicationId,
        String documentTypeCode,
        String institutionName,
        String certificateNumber,
        LocalDate issueDate,
        LocalDate expiryDate,
        String address,
        Double confidenceScore,
        boolean lowConfidence,
        boolean readable,
        String sha256Hash,
        Instant extractedAt
) {
    public static AnomalyExtractionDto from(Document document, ExtractedData data) {
        String hash = document.getSha256Digest() != null && document.getSha256Digest().length > 0
                ? HexFormat.of().formatHex(document.getSha256Digest())
                : null;
        String typeCode = document.getDocumentType() != null ? document.getDocumentType().getCode() : null;
        return new AnomalyExtractionDto(
                document.getId(),
                data != null ? data.getDocumentVersionId() : null,
                document.getApplicationId(),
                typeCode,
                data != null ? data.getInstitutionName() : null,
                data != null ? data.getCertificateNumber() : null,
                data != null ? data.getIssueDate() : null,
                data != null ? data.getExpiryDate() : null,
                data != null ? data.getAddress() : null,
                data != null ? data.getConfidenceScore() : 0.0,
                data == null || data.isLowConfidence(),
                data != null && data.isReadable(),
                hash,
                data != null ? data.getExtractedAt() : null
        );
    }
}
