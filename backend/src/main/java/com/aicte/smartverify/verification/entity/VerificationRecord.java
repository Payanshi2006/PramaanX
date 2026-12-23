package com.aicte.smartverify.verification.entity;

import com.aicte.smartverify.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.Objects;

/**
 * One verification attempt for one document. Records are never overwritten:
 * every attempt becomes a new row so the history shows the source, time and result.
 *
 * <p>{@code applicationId} and {@code documentId} are plain ids for now. They become
 * relations once the Application (M1) and Document (M2) entities are merged.
 */
@Entity
@Table(
        name = "verification_records",
        indexes = {
                @Index(name = "idx_vrec_document", columnList = "document_id"),
                @Index(name = "idx_vrec_application", columnList = "application_id")
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VerificationRecord extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "application_id", nullable = false)
    private Long applicationId;

    @Column(name = "document_id", nullable = false)
    private Long documentId;

    /** The source that was contacted. Null when no registered source applies (e.g. manual review). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_id")
    private VerificationSource source;

    @Enumerated(EnumType.STRING)
    @Column(name = "method", nullable = false, length = 30)
    private VerificationMethod method;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private VerificationStatus status = VerificationStatus.VERIFICATION_PENDING;

    /** Reference or certificate number that was checked, if any. */
    @Column(name = "reference_number", length = 150)
    private String referenceNumber;

    /** Short, human-readable summary of what the source returned. */
    @Column(name = "response_summary", columnDefinition = "TEXT")
    private String responseSummary;

    /** User who confirmed the result. Null for automated checks. */
    @Column(name = "checked_by")
    private Long checkedBy;

    @Column(name = "checked_at")
    private Instant checkedAt;

    /** Stores the result of the check and stamps the time it was recorded. */
    public void recordOutcome(VerificationStatus outcome, String summary, Long checkedByUserId) {
        this.status = Objects.requireNonNull(outcome, "outcome must not be null");
        this.responseSummary = summary;
        this.checkedBy = checkedByUserId;
        this.checkedAt = Instant.now();
    }

    /** True only when an authorised source confirmed the document. */
    public boolean isVerified() {
        return status == VerificationStatus.VERIFIED;
    }

    /** True when the source gave a definite answer (verified, mismatch or expired). */
    public boolean isConclusive() {
        return status == VerificationStatus.VERIFIED
                || status == VerificationStatus.MISMATCH_DETECTED
                || status == VerificationStatus.EXPIRED;
    }

    /**
     * True when a person must confirm the document manually: either the automated check was
     * inconclusive or the source could not be reached. An unavailable source is never "verified".
     */
    public boolean needsHumanReview() {
        return status == VerificationStatus.MANUAL_REVIEW_REQUIRED
                || status == VerificationStatus.SOURCE_UNAVAILABLE;
    }
}
