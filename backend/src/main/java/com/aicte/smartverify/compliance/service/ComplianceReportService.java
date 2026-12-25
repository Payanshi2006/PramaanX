package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.dto.ComplianceReportResponse;
import com.aicte.smartverify.compliance.entity.ComplianceResult;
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
        if (applicationId == null || applicationId <= 0) {
            throw new IllegalArgumentException("applicationId must be a positive number");
        }
        List<ComplianceResult> results = resultRepository.findAllWithRule(applicationId);
        return new ComplianceReportResponse(applicationId,
                scoreCalculator.calculate(results.stream().map(ComplianceResult::getStatus).toList()),
                results.stream().map(ComplianceReportResponse.Item::from).toList());
    }
}
