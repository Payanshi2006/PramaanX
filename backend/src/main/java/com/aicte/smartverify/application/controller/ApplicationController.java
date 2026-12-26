package com.aicte.smartverify.application.controller;

import com.aicte.smartverify.application.dto.ApplicationRequest;
import com.aicte.smartverify.application.dto.ApplicationResponse;
import com.aicte.smartverify.application.entity.ApplicationStatus;
import com.aicte.smartverify.application.service.ApplicationService;
import com.aicte.smartverify.common.dto.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
public class ApplicationController {

    private final ApplicationService applicationService;

    @PostMapping
    public ResponseEntity<ApiResponse<ApplicationResponse>> create(
            @Valid @RequestBody ApplicationRequest request,
            Authentication authentication
    ) {
        ApplicationResponse response = applicationService.create(request, authentication.getName());
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Application created successfully", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ApplicationResponse>>> findAll(
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(required = false) Long institutionId,
            Authentication authentication
    ) {
        List<ApplicationResponse> applications = applicationService.findAll(status, institutionId, authentication.getName());
        return ResponseEntity.ok(ApiResponse.success(applications));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ApplicationResponse>> findById(
            @PathVariable Long id,
            Authentication authentication
    ) {
        ApplicationResponse application = applicationService.findById(id, authentication.getName());
        return ResponseEntity.ok(ApiResponse.success(application));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ApplicationResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody ApplicationRequest request,
            Authentication authentication
    ) {
        ApplicationResponse updated = applicationService.update(id, request, authentication.getName());
        return ResponseEntity.ok(ApiResponse.success("Application updated successfully", updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable Long id,
            Authentication authentication
    ) {
        applicationService.delete(id, authentication.getName());
        return ResponseEntity.ok(ApiResponse.success("Application deleted successfully"));
    }
}
