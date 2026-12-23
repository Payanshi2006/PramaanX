package com.aicte.smartverify.extraction.controller;

import com.aicte.smartverify.common.dto.ApiResponse;
import com.aicte.smartverify.extraction.dto.ExtractedDataResponse;
import com.aicte.smartverify.extraction.service.DocumentExtractionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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
}
