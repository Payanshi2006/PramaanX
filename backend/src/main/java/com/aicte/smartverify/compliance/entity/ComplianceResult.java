package com.aicte.smartverify.compliance.entity;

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
 * The outcome of one {@link ComplianceRule} for one application, with the reason and the
 * document that served as evidence. Results are decision support only: an authorised
 * official makes the final call.
 *
 * <p>{@code applicationId} and {@code documentId} are plain ids until the Application (M1)
 * and Document (M2) entities are merged.
 */
@Entity
@Table(
        name = "compliance_results",
        indexes = {
                @Index(name = "idx_cres_application", columnList = "application_id")
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ComplianceResult extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "application_id", nullable = false)
    private Long applicationId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rule_id", nullable = false)
    private ComplianceRule rule;

    /** Evidence document. Null when the document is missing. */
    @Column(name = "document_id")
    private Long documentId;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ComplianceStatus status = ComplianceStatus.PENDING;

    @Column(name = "reason", length = 500)
    private String reason;

    @Column(name = "evaluated_at")
    private Instant evaluatedAt;

    @Builder.Default
    @Column(name = "overridden", nullable = false)
    private boolean overridden = false;

    @Column(name = "override_comment", length = 500)
    private String overrideComment;

    @Column(name = "overridden_by")
    private Long overriddenBy;

    @Column(name = "overridden_at")
    private Instant overriddenAt;

    /** Stores the evaluation outcome and stamps the time it was evaluated. */
    public void recordOutcome(ComplianceStatus outcome, String outcomeReason, Long evidenceDocumentId) {
        this.status = Objects.requireNonNull(outcome, "outcome must not be null");
        this.reason = outcomeReason;
        this.documentId = evidenceDocumentId;
        this.evaluatedAt = Instant.now();
        this.overridden = false;
        this.overrideComment = null;
        this.overriddenBy = null;
        this.overriddenAt = null;
    }

    /** Records a reviewer override while preserving the original automated reason. */
    public void applyOverride(ComplianceStatus newStatus, String comment, Long reviewerUserId) {
        this.status = Objects.requireNonNull(newStatus, "newStatus must not be null");
        this.overridden = true;
        this.overrideComment = comment;
        this.overriddenBy = reviewerUserId;
        this.overriddenAt = Instant.now();
    }

    /** True when nothing needs to be done: the rule is met or does not apply. */
    public boolean isPassing() {
        return status == ComplianceStatus.COMPLIANT || status == ComplianceStatus.NOT_APPLICABLE;
    }

    /** True when a reviewer should look at this result. */
    public boolean needsAttention() {
        return status == ComplianceStatus.NON_COMPLIANT
                || status == ComplianceStatus.MANUAL_REVIEW_REQUIRED;
    }
}
