package com.aicte.smartverify.institution.controller;

import com.aicte.smartverify.common.dto.ApiResponse;
import com.aicte.smartverify.config.OpenApiConfig;
import com.aicte.smartverify.institution.dto.InstitutionRequest;
import com.aicte.smartverify.institution.dto.InstitutionResponse;
import com.aicte.smartverify.institution.service.InstitutionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Institutions", description = "Institution profile management endpoints")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
@RestController
@RequestMapping("/api/institutions")
@RequiredArgsConstructor
public class InstitutionController {

    private final InstitutionService institutionService;

    @Operation(
            summary = "Create an institution profile",
            description = "Creates a new institution. If created by an INSTITUTION user, automatically links them as primary contact."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Institution created successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation error or duplicate AICTE code"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing, invalid, or expired JWT")
    })
    @PostMapping
    public ResponseEntity<ApiResponse<InstitutionResponse>> create(
            @Valid @RequestBody InstitutionRequest request,
            Authentication authentication
    ) {
        InstitutionResponse response = institutionService.create(request, authentication.getName());
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Institution created successfully", response));
    }

    @Operation(summary = "List institutions", description = "Returns all institution records.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Institutions returned"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing, invalid, or expired JWT")
    })
    @GetMapping
    public ResponseEntity<ApiResponse<List<InstitutionResponse>>> findAll() {
        List<InstitutionResponse> institutions = institutionService.findAll();
        return ResponseEntity.ok(ApiResponse.success(institutions));
    }

    @Operation(summary = "Get institution by ID")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Institution returned"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing, invalid, or expired JWT"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Institution not found")
    })
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<InstitutionResponse>> findById(@PathVariable Long id) {
        InstitutionResponse institution = institutionService.findById(id);
        return ResponseEntity.ok(ApiResponse.success(institution));
    }

    @Operation(summary = "Update institution details")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Institution updated successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation error or duplicate AICTE code"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing, invalid, or expired JWT"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Institution not found")
    })
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<InstitutionResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody InstitutionRequest request
    ) {
        InstitutionResponse updated = institutionService.update(id, request);
        return ResponseEntity.ok(ApiResponse.success("Institution updated successfully", updated));
    }

    @Operation(summary = "Delete an institution")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Institution deleted successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing, invalid, or expired JWT"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Institution not found")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        institutionService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("Institution deleted successfully"));
    }
}
