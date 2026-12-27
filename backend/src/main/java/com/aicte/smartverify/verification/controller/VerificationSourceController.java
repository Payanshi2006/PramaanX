package com.aicte.smartverify.verification.controller;

import com.aicte.smartverify.common.dto.ApiResponse;
import com.aicte.smartverify.verification.dto.VerificationSourceRequest;
import com.aicte.smartverify.verification.dto.VerificationSourceResponse;
import com.aicte.smartverify.verification.service.VerificationSourceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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

/** Admin registry endpoints for allowlisted verification sources. */
@RestController
@RequestMapping("/api/verification/sources")
@RequiredArgsConstructor
public class VerificationSourceController {

    private final VerificationSourceService service;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER')")
    public ResponseEntity<ApiResponse<List<VerificationSourceResponse>>> list(
            @RequestParam(name = "active", required = false) Boolean active) {
        return ResponseEntity.ok(ApiResponse.success(service.list(active)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER')")
    public ResponseEntity<ApiResponse<VerificationSourceResponse>> getById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(ApiResponse.success(service.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<VerificationSourceResponse>> create(
            @Valid @RequestBody VerificationSourceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Verification source added", service.create(request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<VerificationSourceResponse>> update(
            @PathVariable("id") Long id,
            @Valid @RequestBody VerificationSourceRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Verification source updated", service.update(id, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<VerificationSourceResponse>> deactivate(@PathVariable("id") Long id) {
        return ResponseEntity.ok(ApiResponse.success("Verification source deactivated", service.deactivate(id)));
    }
}
