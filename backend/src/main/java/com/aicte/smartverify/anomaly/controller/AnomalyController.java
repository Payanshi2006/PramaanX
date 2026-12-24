package com.aicte.smartverify.anomaly.controller;

import com.aicte.smartverify.anomaly.service.*;
import com.aicte.smartverify.common.dto.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class AnomalyController {
    private final CrossDocumentService service;

    private static void requireReviewer(Authentication auth) {
        if (auth == null || auth.getAuthorities().stream().noneMatch(a ->
                "ROLE_ADMIN".equals(a.getAuthority()) || "ROLE_OFFICER".equals(a.getAuthority())))
            throw new AccessDeniedException("Reviewer access required");
    }

    @PostMapping("/validation/{applicationId}/analyze")
    public ApiResponse<CrossDocumentService.Summary> analyze(@PathVariable long applicationId, Authentication auth) {
        requireReviewer(auth);
        return ApiResponse.success(service.analyze(applicationId));
    }

    private final AnomalyWorkflow workflow;

    @GetMapping("/anomalies/{applicationId}")
    public ApiResponse<java.util.List<AnomalyWorkflow.Item>> list(@PathVariable long applicationId, Authentication auth) {
        requireReviewer(auth);
        return ApiResponse.success(workflow.list(applicationId));
    }

    @PostMapping("/anomalies/{id}/review")
    public ApiResponse<AnomalyWorkflow.Item> review(@PathVariable long id,
            @RequestBody AnomalyWorkflow.Decision decision, Authentication auth) {
        requireReviewer(auth);
        return ApiResponse.success(workflow.review(id, decision, auth.getName()));
    }
}
