package com.aicte.smartverify.verification.controller;

import com.aicte.smartverify.common.dto.ApiResponse;
import com.aicte.smartverify.verification.dto.VerificationRecordResponse;
import com.aicte.smartverify.verification.dto.VerificationRequest;
import com.aicte.smartverify.verification.service.VerificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/** Endpoints to trigger document verification checks. */
@RestController
@RequestMapping("/api/verification")
@RequiredArgsConstructor
public class VerificationController {

    private final VerificationService verificationService;

    @PostMapping("/{documentId}")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','INSTITUTION')")
    public ResponseEntity<ApiResponse<VerificationRecordResponse>> verifyDocument(
            @PathVariable("documentId") Long documentId,
            @Valid @RequestBody VerificationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Verification check recorded",
                        verificationService.verifyDocument(documentId, request)));
    }

    @PostMapping(value = "/{documentId}/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','INSTITUTION')")
    public ResponseEntity<ApiResponse<VerificationRecordResponse>> verifyUpload(
            @PathVariable("documentId") Long documentId,
            @RequestParam("applicationId") Long applicationId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(name = "referenceNumber", required = false) String referenceNumber) throws IOException {
        VerificationRecordResponse result = verificationService.verifyUploadedFile(
                documentId, applicationId, file.getOriginalFilename(),
                file.getContentType(), file.getBytes(), referenceNumber, null);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Verification check recorded", result));
    }
}
