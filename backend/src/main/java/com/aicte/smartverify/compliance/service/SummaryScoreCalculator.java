package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.dto.ComplianceSummary;
import com.aicte.smartverify.compliance.entity.ComplianceStatus;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * Computes an advisory compliance score as the percentage of applicable rules that are
 * {@link ComplianceStatus#COMPLIANT} ({@code NOT_APPLICABLE} rules are excluded from the denominator).
 */
@Component
public class SummaryScoreCalculator {

    /**
     * Summarizes a list of rule statuses into counts, percentage score, and overall status.
     *
     * @param statuses individual rule outcomes for an application
     * @return advisory summary; returns score {@code 0} and {@code PENDING} when empty
     */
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
