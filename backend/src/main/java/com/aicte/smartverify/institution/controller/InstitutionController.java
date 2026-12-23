package com.aicte.smartverify.institution.controller;

import com.aicte.smartverify.common.dto.ApiResponse;
import com.aicte.smartverify.institution.dto.InstitutionRequest;
import com.aicte.smartverify.institution.dto.InstitutionResponse;
import com.aicte.smartverify.institution.service.InstitutionService;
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

@RestController
@RequestMapping("/api/institutions")
@RequiredArgsConstructor
public class InstitutionController {

    private final InstitutionService institutionService;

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

    @GetMapping
    public ResponseEntity<ApiResponse<List<InstitutionResponse>>> findAll() {
        List<InstitutionResponse> institutions = institutionService.findAll();
        return ResponseEntity.ok(ApiResponse.success(institutions));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<InstitutionResponse>> findById(@PathVariable Long id) {
        InstitutionResponse institution = institutionService.findById(id);
        return ResponseEntity.ok(ApiResponse.success(institution));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<InstitutionResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody InstitutionRequest request
    ) {
        InstitutionResponse updated = institutionService.update(id, request);
        return ResponseEntity.ok(ApiResponse.success("Institution updated successfully", updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        institutionService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("Institution deleted successfully"));
    }
}
