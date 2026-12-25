package com.aicte.smartverify.compliance.controller;

import com.aicte.smartverify.common.dto.ApiResponse;
import com.aicte.smartverify.compliance.dto.ComplianceReportResponse;
import com.aicte.smartverify.compliance.dto.EvaluationRequest;
import com.aicte.smartverify.compliance.service.ComplianceReportService;
import com.aicte.smartverify.compliance.service.ComplianceResultService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Evaluate and view an application's compliance checklist. Limited to staff until
 * application ownership (M1) can be checked for institutions.
 */
@RestController
@RequestMapping("/api/compliance")
@RequiredArgsConstructor
public class ComplianceController {

    private final ComplianceResultService resultService;
    private final ComplianceReportService reportService;

    @GetMapping("/{applicationId}")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER')")
    public ResponseEntity<ApiResponse<ComplianceReportResponse>> get(
            @PathVariable("applicationId") Long applicationId) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getReport(applicationId)));
    }

    @PostMapping("/{applicationId}/evaluate")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER')")
    public ResponseEntity<ApiResponse<ComplianceReportResponse>> evaluate(
            @PathVariable("applicationId") Long applicationId,
            @Valid @RequestBody EvaluationRequest request) {
        resultService.evaluateAndSave(applicationId, request.category(), request.documents());
        return ResponseEntity.ok(ApiResponse.success("Compliance evaluated",
                reportService.getReport(applicationId)));
    }
}
