package com.aicte.smartverify.dashboard.controller;

import com.aicte.smartverify.dashboard.dto.DashboardSummary;
import com.aicte.smartverify.dashboard.service.DashboardService;
import com.aicte.smartverify.common.dto.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController @RequiredArgsConstructor @RequestMapping("/api/dashboard")
public class DashboardController {
    private final DashboardService service;
    @GetMapping("/summary")
    public ApiResponse<DashboardSummary> summary(Authentication auth) {
        return ApiResponse.success(service.summary(auth));
    }
}
