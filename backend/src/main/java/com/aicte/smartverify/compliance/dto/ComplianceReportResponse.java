package com.aicte.smartverify.compliance.dto;

import com.aicte.smartverify.compliance.entity.ComplianceResult;
import com.aicte.smartverify.compliance.entity.ComplianceStatus;

import java.time.Instant;
import java.util.List;

public record ComplianceReportResponse(Long applicationId, ComplianceSummary summary, List<Item> items) {

    public record Item(String ruleCode, String description, boolean mandatory, ComplianceStatus status,
                       String reason, Long documentId, Instant evaluatedAt) {

        public static Item from(ComplianceResult r) {
            return new Item(r.getRule().getRuleCode(), r.getRule().getDescription(), r.getRule().isMandatory(),
                    r.getStatus(), r.getReason(), r.getDocumentId(), r.getEvaluatedAt());
        }
    }
}
