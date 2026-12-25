package com.aicte.smartverify.compliance.dto;

import com.aicte.smartverify.compliance.entity.ComplianceStatus;

public record ComplianceSummary(int score, ComplianceStatus overallStatus, int total,
                                int compliant, int nonCompliant, int manualReview, int notApplicable) {
}
