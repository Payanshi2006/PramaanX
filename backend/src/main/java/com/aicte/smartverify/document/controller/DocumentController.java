package com.aicte.smartverify.document.controller;

import com.aicte.smartverify.common.dto.ApiResponse;
import com.aicte.smartverify.document.dto.DocumentResponseDto;
import com.aicte.smartverify.document.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<DocumentResponseDto>> uploadDocument(
            @RequestParam("file") MultipartFile file,
            @RequestParam("applicationId") Long applicationId,
            @RequestParam("documentTypeCode") String documentTypeCode,
            @RequestParam(value = "institutionId", required = false) Long institutionId,
            @RequestParam(value = "uploadedBy", required = false) Long uploadedBy
    ) {
        DocumentResponseDto response = documentService.upload(
                file,
                applicationId,
                documentTypeCode,
                institutionId,
                uploadedBy
        );
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Document uploaded successfully", response));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<DocumentResponseDto>> getDocumentById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(documentService.getById(id)));
    }

    @GetMapping("/application/{applicationId}")
    public ResponseEntity<ApiResponse<List<DocumentResponseDto>>> getDocumentsByApplication(
            @PathVariable Long applicationId
    ) {
        return ResponseEntity.ok(ApiResponse.success(documentService.getByApplicationId(applicationId)));
    }
}
