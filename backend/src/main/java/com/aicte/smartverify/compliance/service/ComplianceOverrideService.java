package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.activity.service.WorkspaceAccess;
import com.aicte.smartverify.audit.entity.AuditAction;
import com.aicte.smartverify.audit.service.AuditService;
import com.aicte.smartverify.auth.entity.User;
import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.compliance.dto.ComplianceReportResponse;
import com.aicte.smartverify.compliance.dto.OverrideRequest;
import com.aicte.smartverify.compliance.entity.ComplianceResult;
import com.aicte.smartverify.compliance.entity.ComplianceStatus;
import com.aicte.smartverify.compliance.repository.ComplianceResultRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Allows authorised reviewers to override manual-review compliance items. */
@Service
@RequiredArgsConstructor
public class ComplianceOverrideService {

    static final int MIN_COMMENT_LENGTH = 10;
    static final int MAX_COMMENT_LENGTH = 500;

    private final ComplianceResultRepository resultRepository;
    private final WorkspaceAccess access;
    private final AuditService auditService;

    @Transactional
    public ComplianceReportResponse.Item override(Long applicationId, Long resultId,
                                                    OverrideRequest request, Authentication authentication) {
        if (applicationId == null || applicationId <= 0) {
            throw new IllegalArgumentException("applicationId must be a positive number");
        }
        if (resultId == null || resultId <= 0) {
            throw new IllegalArgumentException("resultId must be a positive number");
        }
        if (request == null || request.status() == null) {
            throw new IllegalArgumentException("Target compliance status is required");
        }
        if (request.status() == ComplianceStatus.PENDING) {
            throw new IllegalArgumentException("Cannot override a checklist item to PENDING");
        }
        String comment = validateComment(request.comment());

        User reviewer = access.currentUser(authentication);
        access.requireApplication(applicationId, reviewer);

        ComplianceResult result = resultRepository.findById(resultId)
                .filter(r -> applicationId.equals(r.getApplicationId()))
                .orElseThrow(() -> new ResourceNotFoundException("Compliance result", "id", resultId));

        if (result.getStatus() != ComplianceStatus.MANUAL_REVIEW_REQUIRED && !result.isOverridden()) {
            throw new IllegalStateException(
                    "Only MANUAL_REVIEW_REQUIRED or previously overridden items can be overridden");
        }

        ComplianceStatus previousStatus = result.getStatus();
        String ruleCode = result.getRule() != null ? result.getRule().getRuleCode() : ("result #" + resultId);
        result.applyOverride(request.status(), comment, reviewer.getId());
        ComplianceResult saved = resultRepository.save(result);
        auditService.log(applicationId, AuditAction.COMPLIANCE_OVERRIDDEN,
                buildAuditSummary(ruleCode, previousStatus, request.status(), comment), authentication);
        return ComplianceReportResponse.Item.from(saved);
    }

    private String buildAuditSummary(String ruleCode, ComplianceStatus previousStatus,
                                     ComplianceStatus newStatus, String comment) {
        String base = "Overrode rule " + ruleCode + " from " + previousStatus
                + " to " + newStatus + " — " + comment;
        return base.length() > 500 ? base.substring(0, 497) + "..." : base;
    }

    private String validateComment(String rawComment) {
        String trimmed = rawComment == null ? "" : rawComment.strip();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Override justification comment is required");
        }
        if (trimmed.length() < MIN_COMMENT_LENGTH || trimmed.length() > MAX_COMMENT_LENGTH) {
            throw new IllegalArgumentException(
                    "Override comment must be between " + MIN_COMMENT_LENGTH + " and " + MAX_COMMENT_LENGTH + " characters");
        }
        return trimmed;
    }
}
