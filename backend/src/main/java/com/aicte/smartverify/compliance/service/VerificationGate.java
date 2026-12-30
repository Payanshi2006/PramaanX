package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.entity.ComplianceStatus;
import com.aicte.smartverify.verification.entity.VerificationRecord;
import org.springframework.stereotype.Component;

/**
 * Adjusts a passing compliance outcome using the latest verification record of its document.
 *
 * <p>Enforces the safety guarantee that an unsupported, deactivated, pending, inconclusive,
 * or unavailable verification source is never treated as {@link ComplianceStatus#COMPLIANT}.
 */
@Component
public class VerificationGate {

    /**
     * Applies the verification gate to a preliminary rule outcome.
     *
     * @param outcome    outcome produced by the underlying document or expiry rule
     * @param documentId identifier of the evidence document being checked
     * @param latest     most recent verification record for that document, or {@code null}
     * @return original outcome if verified or already non-compliant; otherwise downgraded status
     */
    public RuleOutcome apply(RuleOutcome outcome, Long documentId, VerificationRecord latest) {
        if (outcome.status() != ComplianceStatus.COMPLIANT) {
            return outcome;
        }
        if (latest == null) {
            return new RuleOutcome(outcome.status(),
                    outcome.reason() + " (source verification not yet run)", outcome.documentId());
        }
        if (latest.getSource() != null && !latest.getSource().isActive()) {
            return manual("Verification source is no longer supported", documentId);
        }
        return switch (latest.getStatus()) {
            case VERIFIED -> outcome;
            case MISMATCH_DETECTED -> new RuleOutcome(ComplianceStatus.NON_COMPLIANT,
                    "Source returned different details", documentId);
            case EXPIRED -> new RuleOutcome(ComplianceStatus.NON_COMPLIANT,
                    "Source reports the document has expired", documentId);
            case SOURCE_UNAVAILABLE -> manual("Verification source is unavailable", documentId);
            case VERIFICATION_PENDING -> manual("Source confirmation is pending", documentId);
            case MANUAL_REVIEW_REQUIRED -> manual("Unsupported or inconclusive source check", documentId);
        };
    }

    private RuleOutcome manual(String reason, Long documentId) {
        return new RuleOutcome(ComplianceStatus.MANUAL_REVIEW_REQUIRED, reason, documentId);
    }
}
