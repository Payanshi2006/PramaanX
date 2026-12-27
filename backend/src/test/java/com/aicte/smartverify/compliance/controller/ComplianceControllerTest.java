package com.aicte.smartverify.compliance.controller;

import com.aicte.smartverify.activity.service.WorkspaceAccess;
import com.aicte.smartverify.common.exception.GlobalExceptionHandler;
import com.aicte.smartverify.compliance.dto.ComplianceReportResponse;
import com.aicte.smartverify.compliance.dto.ComplianceSummary;
import com.aicte.smartverify.compliance.entity.ComplianceStatus;
import com.aicte.smartverify.compliance.service.ApplicationDocumentSnapshotProvider;
import com.aicte.smartverify.compliance.service.ComplianceOverrideService;
import com.aicte.smartverify.compliance.service.ComplianceReportService;
import com.aicte.smartverify.compliance.service.ComplianceResultService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ComplianceControllerTest {

    @Mock private ComplianceResultService resultService;
    @Mock private ComplianceReportService reportService;
    @Mock private ComplianceOverrideService overrideService;
    @Mock private ApplicationDocumentSnapshotProvider snapshotProvider;
    @Mock private WorkspaceAccess access;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ComplianceController(
                        resultService, reportService, overrideService, snapshotProvider, access))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getFiltersByStatusAndRejectsUnknownStatus() throws Exception {
        ComplianceSummary summary = new ComplianceSummary(50, ComplianceStatus.MANUAL_REVIEW_REQUIRED, 2, 1, 0, 1, 0);
        when(reportService.getReport(10L, ComplianceStatus.MANUAL_REVIEW_REQUIRED))
                .thenReturn(new ComplianceReportResponse(10L, summary, List.of()));

        mockMvc.perform(get("/api/compliance/10").param("status", "manual_review_required"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.summary.manualReview").value(1));

        mockMvc.perform(get("/api/compliance/10").param("status", "INVALID_STATE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void overrideReturns200AndRejectsShortOrBlankComment() throws Exception {
        ComplianceReportResponse.Item item = new ComplianceReportResponse.Item(
                5L, "EOA-MAN-01", "Manual rule", true, ComplianceStatus.COMPLIANT,
                "Needs review", 12L, Instant.EPOCH, true, "Verified with issuer", 9L, Instant.EPOCH);
        when(overrideService.override(eq(10L), eq(5L), any(), any())).thenReturn(item);

        mockMvc.perform(post("/api/compliance/10/results/5/override")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLIANT\",\"comment\":\"Verified with issuer directly\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.overridden").value(true))
                .andExpect(jsonPath("$.data.status").value("COMPLIANT"));

        mockMvc.perform(post("/api/compliance/10/results/5/override")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLIANT\",\"comment\":\"ok\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/compliance/10/results/5/override")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLIANT\",\"comment\":\"   \"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(resultService);
    }
}
