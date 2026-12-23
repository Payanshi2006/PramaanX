package com.aicte.smartverify.document.controller;

import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.document.entity.Document;
import com.aicte.smartverify.document.repository.DocumentRepository;
import com.aicte.smartverify.document.service.DocumentAccessGuard;
import com.aicte.smartverify.document.service.LocalStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentFileController {

    private final DocumentRepository documentRepository;
    private final LocalStorageService storageService;
    private final DocumentAccessGuard accessGuard;

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable("id") Long id, Authentication authentication) {
        return serve(id, authentication, ContentDisposition.attachment());
    }

    @GetMapping("/{id}/preview")
    public ResponseEntity<Resource> preview(@PathVariable("id") Long id, Authentication authentication) {
        return serve(id, authentication, ContentDisposition.inline());
    }

    private ResponseEntity<Resource> serve(Long id, Authentication authentication,
                                           ContentDisposition.Builder disposition) {
        Document document = documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document", "id", id));
        accessGuard.requireAccess(document, authentication);

        Path file = storageService.resolveSafePath(document.getStorageKey());
        if (!Files.isRegularFile(file)) {
            throw new ResourceNotFoundException("Stored file is missing for document " + id);
        }
        String header = disposition
                .filename(document.getOriginalFilename(), StandardCharsets.UTF_8)
                .build()
                .toString();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(document.getMimeType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, header)
                .cacheControl(CacheControl.noStore())
                .body(new FileSystemResource(file));
    }
}
