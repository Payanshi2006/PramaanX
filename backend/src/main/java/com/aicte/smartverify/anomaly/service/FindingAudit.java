package com.aicte.smartverify.anomaly.service;

import com.aicte.smartverify.anomaly.entity.Anomaly;
import com.aicte.smartverify.audit.entity.AuditAction;
import com.aicte.smartverify.audit.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class FindingAudit {
    private final AuditService audit;

    void generated(long applicationId, Anomaly row) {
        String source = row.getAnalysis() == null ? "Local" : "Advisory AI";
        String summary = source + " finding #" + row.getId() + " " + row.getSeverity()
                + " " + row.getAnomalyType() + (row.getFieldName() == null ? "" : " on " + row.getFieldName());
        audit.log(applicationId, AuditAction.ANOMALY_GENERATED, summary,
                SecurityContextHolder.getContext().getAuthentication());
    }

    void reviewed(long applicationId, com.aicte.smartverify.anomaly.entity.AnomalyReview decision,
                  org.springframework.security.core.Authentication actor) {
        audit.log(applicationId, AuditAction.ANOMALY_REVIEWED,
                "Finding #" + decision.getAnomaly().getId() + " changed from "
                        + decision.getPreviousStatus() + " to " + decision.getNewStatus(), actor);
    }
}
