package com.aicte.smartverify.verification.dto;

import com.aicte.smartverify.verification.entity.VerificationMethod;
import com.aicte.smartverify.verification.entity.VerificationRecord;
import com.aicte.smartverify.verification.entity.VerificationSource;
import com.aicte.smartverify.verification.entity.VerificationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** A saved verification record as returned by the API. */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VerificationRecordResponse {

    private Long id;
    private Long applicationId;
    private Long documentId;
    private Long sourceId;
    private String sourceName;
    private VerificationMethod method;
    private VerificationStatus status;
    private String referenceNumber;
    private String responseSummary;
    private boolean verified;
    private boolean needsHumanReview;
    private Long checkedBy;
    private Instant checkedAt;
    private Instant createdAt;

    public static VerificationRecordResponse from(VerificationRecord record) {
        VerificationSource source = record.getSource();
        return VerificationRecordResponse.builder()
                .id(record.getId())
                .applicationId(record.getApplicationId())
                .documentId(record.getDocumentId())
                .sourceId(source != null ? source.getId() : null)
                .sourceName(source != null ? source.getName() : null)
                .method(record.getMethod())
                .status(record.getStatus())
                .referenceNumber(record.getReferenceNumber())
                .responseSummary(record.getResponseSummary())
                .verified(record.isVerified())
                .needsHumanReview(record.needsHumanReview())
                .checkedBy(record.getCheckedBy())
                .checkedAt(record.getCheckedAt())
                .createdAt(record.getCreatedAt())
                .build();
    }
}
