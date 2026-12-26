package com.aicte.smartverify.application.controller;

import com.aicte.smartverify.application.dto.ApplicationDecisionRequest;
import com.aicte.smartverify.application.dto.ApplicationRequest;
import com.aicte.smartverify.application.dto.ApplicationResponse;
import com.aicte.smartverify.application.entity.ApplicationStatus;
import com.aicte.smartverify.application.service.ApplicationService;
import com.aicte.smartverify.common.dto.ApiResponse;
import com.aicte.smartverify.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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

@Tag(name = "Applications", description = "Institutional AICTE application draft and lifecycle endpoints")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
public class ApplicationController {

    private final ApplicationService applicationService;

    @Operation(
            summary = "Create an application draft",
            description = "Creates a new DRAFT application for an institution accessible to the authenticated user."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Application created successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation error or non-consecutive academic year"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing, invalid, or expired JWT"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "No access to the specified institution"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Institution not found")
    })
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

    @Operation(
            summary = "List applications",
            description = "Returns all applications for ADMIN/OFFICER users, or only applications belonging to institutions linked to the caller."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Applications returned"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing, invalid, or expired JWT"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Requested institutionId is not accessible to the caller")
    })
    @GetMapping
    public ResponseEntity<ApiResponse<List<ApplicationResponse>>> findAll(
            @Parameter(description = "Filter by application status") @RequestParam(required = false) ApplicationStatus status,
            @Parameter(description = "Filter by institution ID") @RequestParam(required = false) Long institutionId,
            Authentication authentication
    ) {
        List<ApplicationResponse> applications = applicationService.findAll(status, institutionId, authentication.getName());
        return ResponseEntity.ok(ApiResponse.success(applications));
    }

    @Operation(
            summary = "Get application by ID",
            description = "Returns application details if the caller is privileged or linked to the application's institution."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Application returned"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing, invalid, or expired JWT"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "No access to this application"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Application not found")
    })
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ApplicationResponse>> findById(
            @PathVariable Long id,
            Authentication authentication
    ) {
        ApplicationResponse application = applicationService.findById(id, authentication.getName());
        return ResponseEntity.ok(ApiResponse.success(application));
    }

    @Operation(
            summary = "Update a DRAFT application",
            description = "Updates editable fields on a DRAFT application accessible to the authenticated user."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Application updated successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation error, invalid academic year, or application is not in DRAFT status"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing, invalid, or expired JWT"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "No access to this application or target institution"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Application or institution not found")
    })
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ApplicationResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody ApplicationRequest request,
            Authentication authentication
    ) {
        ApplicationResponse updated = applicationService.update(id, request, authentication.getName());
        return ResponseEntity.ok(ApiResponse.success("Application updated successfully", updated));
    }

    @Operation(
            summary = "Delete a DRAFT application",
            description = "Deletes a DRAFT application accessible to the authenticated user."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Application deleted successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Application is not in DRAFT status"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing, invalid, or expired JWT"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "No access to this application"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Application not found")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable Long id,
            Authentication authentication
    ) {
        applicationService.delete(id, authentication.getName());
        return ResponseEntity.ok(ApiResponse.success("Application deleted successfully"));
    }

    @Operation(
            summary = "Submit a DRAFT application",
            description = "Transitions an application from DRAFT to SUBMITTED and records an audit event."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Application submitted successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing, invalid, or expired JWT"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "No access to this application"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Application not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Invalid status transition")
    })
    @PostMapping("/{id}/submit")
    public ResponseEntity<ApiResponse<ApplicationResponse>> submit(
            @PathVariable Long id,
            Authentication authentication
    ) {
        ApplicationResponse submitted = applicationService.submit(id, authentication.getName());
        return ResponseEntity.ok(ApiResponse.success("Application submitted successfully", submitted));
    }

    @Operation(
            summary = "Record reviewer decision on an application",
            description = "OFFICER or ADMIN endpoint to move an application to UNDER_REVIEW, APPROVED, or REJECTED. Terminal decisions (APPROVED/REJECTED) require a non-blank comment."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Application status updated"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation error, disallowed target status, or missing decision comment"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing, invalid, or expired JWT"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Requires OFFICER or ADMIN role"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Application not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Invalid status transition")
    })
    @PreAuthorize("hasAnyRole('OFFICER', 'ADMIN')")
    @PostMapping("/{id}/decision")
    public ResponseEntity<ApiResponse<ApplicationResponse>> applyDecision(
            @PathVariable Long id,
            @Valid @RequestBody ApplicationDecisionRequest request,
            Authentication authentication
    ) {
        ApplicationResponse updated = applicationService.applyDecision(id, request, authentication.getName());
        return ResponseEntity.ok(ApiResponse.success("Application decision recorded successfully", updated));
    }
}
