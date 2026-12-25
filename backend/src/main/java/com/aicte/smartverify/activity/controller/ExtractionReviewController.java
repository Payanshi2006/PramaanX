package com.aicte.smartverify.activity.controller;

import com.aicte.smartverify.activity.service.ExtractionReviewService;
import com.aicte.smartverify.common.dto.ApiResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController @RequiredArgsConstructor @RequestMapping("/api/applications")
public class ExtractionReviewController {
    private final ExtractionReviewService service;
    @GetMapping("/{applicationId}/extractions")
    public ApiResponse<List<ExtractionReviewService.Review>> list(@PathVariable Long applicationId, Authentication auth) {
        return ApiResponse.success(service.list(applicationId, auth));
    }
}
