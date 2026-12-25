package com.aicte.smartverify.document.controller;

import com.aicte.smartverify.common.dto.ApiResponse;
import com.aicte.smartverify.document.dto.DocumentResponseDto;
import com.aicte.smartverify.document.repository.DocumentRepository;
import com.aicte.smartverify.document.service.DocumentAccessGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
public class ApplicationDocumentController {

    private final com.aicte.smartverify.activity.service.WorkspaceAccess workspaceAccess;
    private final DocumentRepository documentRepository;
    private final DocumentAccessGuard accessGuard;

    @Transactional(readOnly = true)
    @GetMapping("/{id}/documents")
    public ResponseEntity<ApiResponse<List<DocumentResponseDto>>> list(
            @PathVariable("id") Long applicationId, Authentication authentication) {
        workspaceAccess.requireApplication(applicationId, workspaceAccess.currentUser(authentication));
        List<DocumentResponseDto> documents = documentRepository
                .findByApplicationIdOrderByCreatedAtDesc(applicationId).stream()
                .filter(document -> accessGuard.canAccess(document, authentication))
                .map(DocumentResponseDto::fromEntity)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(documents));
    }
}
