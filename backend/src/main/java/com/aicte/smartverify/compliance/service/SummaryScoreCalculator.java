package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.dto.ComplianceSummary;
import com.aicte.smartverify.compliance.entity.ComplianceStatus;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/** Score = compliant rules as a percentage of applicable rules. It is advisory only. */
@Component
public class SummaryScoreCalculator {

    public ComplianceSummary calculate(List<ComplianceStatus> statuses) {
        int total = statuses.size();
        int compliant = count(statuses, ComplianceStatus.COMPLIANT);
        int failed = count(statuses, ComplianceStatus.NON_COMPLIANT);
        int manual = count(statuses, ComplianceStatus.MANUAL_REVIEW_REQUIRED);
        int skipped = count(statuses, ComplianceStatus.NOT_APPLICABLE);
        int applicable = total - skipped;
        int score = applicable == 0 ? 0 : (int) Math.round(compliant * 100.0 / applicable);

        ComplianceStatus overall;
        if (failed > 0) {
            overall = ComplianceStatus.NON_COMPLIANT;
        } else if (manual > 0) {
            overall = ComplianceStatus.MANUAL_REVIEW_REQUIRED;
        } else if (applicable == 0 || compliant < applicable) {
            overall = ComplianceStatus.PENDING;
        } else {
            overall = ComplianceStatus.COMPLIANT;
        }
        return new ComplianceSummary(score, overall, total, compliant, failed, manual, skipped);
    }

    private int count(List<ComplianceStatus> statuses, ComplianceStatus status) {
        return Collections.frequency(statuses, status);
    }
}
