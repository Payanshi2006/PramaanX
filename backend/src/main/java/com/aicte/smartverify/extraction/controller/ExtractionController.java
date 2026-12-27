package com.aicte.smartverify.extraction.controller;

import com.aicte.smartverify.common.dto.ApiResponse;
import com.aicte.smartverify.extraction.dto.DocumentProcessingStatusDto;
import com.aicte.smartverify.extraction.dto.ExtractedDataResponse;
import com.aicte.smartverify.extraction.dto.UpdateExtractedDataRequest;
import com.aicte.smartverify.extraction.service.DocumentExtractionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class ExtractionController {

    private final DocumentExtractionService extractionService;

    @PostMapping("/{id}/extract")
    public ResponseEntity<ApiResponse<ExtractedDataResponse>> extract(
            @PathVariable("id") Long id, Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(extractionService.extract(id, authentication)));
    }

    @PostMapping("/{id}/re-extract")
    public ResponseEntity<ApiResponse<ExtractedDataResponse>> reExtract(
            @PathVariable("id") Long id, Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(extractionService.reExtract(id, authentication)));
    }

    @PutMapping("/{id}/extracted-data")
    public ResponseEntity<ApiResponse<ExtractedDataResponse>> updateExtractedData(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateExtractedDataRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(
                extractionService.updateExtractedData(id, request, authentication)));
    }

    @GetMapping("/{id}/status")
    public ResponseEntity<ApiResponse<DocumentProcessingStatusDto>> getStatus(
            @PathVariable("id") Long id, Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(
                extractionService.getProcessingStatus(id, authentication)));
    }
}
