package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.dto.ComplianceReportResponse;
import com.aicte.smartverify.compliance.entity.ComplianceResult;
import com.aicte.smartverify.compliance.entity.ComplianceStatus;
import com.aicte.smartverify.compliance.repository.ComplianceResultRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Builds the saved checklist and summary for one application. */
@Service
@RequiredArgsConstructor
public class ComplianceReportService {

    private final ComplianceResultRepository resultRepository;
    private final SummaryScoreCalculator scoreCalculator;

    @Transactional(readOnly = true)
    public ComplianceReportResponse getReport(Long applicationId) {
        return getReport(applicationId, null);
    }

    /** Returns the checklist, optionally filtered by status; summary always covers all items. */
    @Transactional(readOnly = true)
    public ComplianceReportResponse getReport(Long applicationId, ComplianceStatus statusFilter) {
        if (applicationId == null || applicationId <= 0) {
            throw new IllegalArgumentException("applicationId must be a positive number");
        }
        List<ComplianceResult> allResults = resultRepository.findAllWithRule(applicationId);
        List<ComplianceReportResponse.Item> items = allResults.stream()
                .filter(r -> statusFilter == null || r.getStatus() == statusFilter)
                .map(ComplianceReportResponse.Item::from)
                .toList();
        return new ComplianceReportResponse(applicationId,
                scoreCalculator.calculate(allResults.stream().map(ComplianceResult::getStatus).toList()),
                items);
    }
}
