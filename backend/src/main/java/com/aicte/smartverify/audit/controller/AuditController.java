package com.aicte.smartverify.audit.controller;

import com.aicte.smartverify.audit.dto.AuditEntry;
import com.aicte.smartverify.audit.service.AuditQueryService;
import com.aicte.smartverify.common.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController @RequiredArgsConstructor @RequestMapping("/api/audit")
public class AuditController {
    private final AuditQueryService service;
    @GetMapping("/{applicationId}")
    public ApiResponse<ActivityPage<AuditEntry>> list(@PathVariable Long applicationId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size, Authentication auth) {
        return ApiResponse.success(service.list(applicationId, page, size, auth));
    }
}
