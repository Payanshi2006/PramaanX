package com.aicte.smartverify.activity.controller;

import com.aicte.smartverify.activity.service.ApplicationUploadService;
import com.aicte.smartverify.common.dto.ApiResponse;
import com.aicte.smartverify.document.dto.DocumentResponseDto;
import com.aicte.smartverify.document.repository.DocumentTypeRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController @RequiredArgsConstructor @RequestMapping("/api")
public class ApplicationUploadController {
    private final ApplicationUploadService uploads;
    private final DocumentTypeRepository types;
    public record TypeOption(String code, String name, String allowedMimeTypes, Long maxSizeBytes) {}

    @GetMapping("/document-types")
    public ApiResponse<List<TypeOption>> types() {
        return ApiResponse.success(types.findAllByActiveTrueOrderByNameAsc().stream()
                .map(type -> new TypeOption(type.getCode(), type.getName(), type.getAllowedMimeTypes(), type.getMaxSizeBytes())).toList());
    }

    @PostMapping(value = "/applications/{applicationId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<DocumentResponseDto>> upload(@PathVariable Long applicationId,
            @RequestParam("file") MultipartFile file, @RequestParam("documentTypeCode") String code, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Document uploaded successfully", uploads.upload(applicationId, file, code, auth)));
    }
}
