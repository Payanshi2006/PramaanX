package com.aicte.smartverify.anomaly.controller;

import com.aicte.smartverify.anomaly.service.*;
import com.aicte.smartverify.common.dto.ApiResponse;
import com.aicte.smartverify.document.service.LocalStorageService;
import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class AnomalyController {
    private final ApplicationAnalysis service;

    private static void requireReviewer(Authentication auth) {
        if (auth == null || auth.getAuthorities().stream().noneMatch(a ->
                "ROLE_ADMIN".equals(a.getAuthority()) || "ROLE_OFFICER".equals(a.getAuthority())))
            throw new AccessDeniedException("Reviewer access required");
    }

    @PostMapping("/validation/{applicationId}/analyze")
    public ApiResponse<ApplicationAnalysis.Summary> analyze(@PathVariable long applicationId, Authentication auth) {
        requireReviewer(auth);
        return ApiResponse.success(service.analyze(applicationId));
    }

    private final AnomalyWorkflow workflow;

    @GetMapping("/anomalies/{applicationId}/summary")
    public ApiResponse<AnomalyWorkflow.Counts> summary(@PathVariable long applicationId, Authentication auth) {
        requireReviewer(auth);
        return ApiResponse.success(workflow.summary(applicationId));
    }

    @GetMapping("/anomalies/{applicationId}")
    public ApiResponse<java.util.List<AnomalyWorkflow.Item>> list(@PathVariable long applicationId,
            @RequestParam(required = false) String severity, Authentication auth) {
        requireReviewer(auth);
        com.aicte.smartverify.anomaly.entity.AnomalySeverity filter = null;
        if (severity != null && !severity.isBlank()) {
            try {
                filter = com.aicte.smartverify.anomaly.entity.AnomalySeverity.valueOf(severity.strip().toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException invalid) {
                throw new IllegalArgumentException("Choose LOW, MEDIUM or HIGH severity.");
            }
        }
        return ApiResponse.success(workflow.list(applicationId, filter));
    }

    @PostMapping("/anomalies/{id}/review")
    public ApiResponse<AnomalyWorkflow.Item> review(@PathVariable long id,
            @RequestBody AnomalyWorkflow.Decision decision, Authentication auth) {
        requireReviewer(auth);
        return ApiResponse.success(workflow.review(id, decision, auth));
    }

    private final LocalStorageService storage;

    @GetMapping("/anomalies/{id}/documents/{documentId}/versions/{versionId}")
    public ResponseEntity<FileSystemResource> evidence(@PathVariable long id, @PathVariable long documentId,
            @PathVariable long versionId, Authentication auth) {
        requireReviewer(auth);
        var version = workflow.evidence(id, documentId, versionId);
        var file = new FileSystemResource(storage.resolveSafePath(version.getStorageKey()));
        if (!file.isReadable()) throw new ResourceNotFoundException("Stored evidence not found");
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment")
                .contentType(MediaType.parseMediaType(version.getMimeType())).body(file);
    }
}
