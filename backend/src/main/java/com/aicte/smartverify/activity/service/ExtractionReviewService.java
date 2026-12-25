package com.aicte.smartverify.activity.service;

import com.aicte.smartverify.document.dto.DocumentResponseDto;
import com.aicte.smartverify.document.repository.DocumentRepository;
import com.aicte.smartverify.document.repository.DocumentVersionRepository;
import com.aicte.smartverify.document.service.DocumentAccessGuard;
import com.aicte.smartverify.extraction.dto.ExtractedDataResponse;
import com.aicte.smartverify.extraction.repository.ExtractedDataRepository;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor
public class ExtractionReviewService {
    private final WorkspaceAccess access;
    private final DocumentAccessGuard documentAccess;
    private final DocumentRepository documents;
    private final DocumentVersionRepository versions;
    private final ExtractedDataRepository extractions;

    public record Review(DocumentResponseDto document, ExtractedDataResponse extraction, boolean currentVersion) {}

    @Transactional(readOnly = true)
    public List<Review> list(Long applicationId, Authentication auth) {
        access.requireApplication(applicationId, access.currentUser(auth));
        return documents.findByApplicationIdOrderByCreatedAtDesc(applicationId).stream()
                .filter(document -> documentAccess.canAccess(document, auth))
                .map(document -> {
                    var version = versions.findByDocumentIdAndVersionNumber(document.getId(), document.getCurrentVersion());
                    var currentExtraction = version.flatMap(current -> extractions
                            .findFirstByDocumentIdAndDocumentVersionIdOrderByCreatedAtDescIdDesc(document.getId(), current.getId()));
                    // Prefer the same current-version extraction used by M3's latest analysis.
                    // Fall back only to show a clearly stale/unknown result if the current file has none.
                    var latest = currentExtraction.isPresent() ? currentExtraction
                            : extractions.findFirstByDocumentIdOrderByCreatedAtDescIdDesc(document.getId());
                    boolean current = latest.isPresent() && version.isPresent() && latest.get().getDocumentVersionId() != null
                            && Objects.equals(latest.get().getDocumentVersionId(), version.get().getId());
                    return new Review(DocumentResponseDto.fromEntity(document), latest.map(ExtractedDataResponse::from).orElse(null), current);
                }).toList();
    }
}
