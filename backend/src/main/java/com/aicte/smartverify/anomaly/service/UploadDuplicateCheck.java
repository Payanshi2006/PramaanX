package com.aicte.smartverify.anomaly.service;

import com.aicte.smartverify.anomaly.dto.DuplicateCheckRequest;
import com.aicte.smartverify.application.repository.ApplicationRepository;
import com.aicte.smartverify.document.entity.DocumentVersion;
import com.aicte.smartverify.document.service.LocalStorageService;
import java.io.IOException;
import java.io.UncheckedIOException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.*;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class UploadDuplicateCheck {
    private final ApplicationRepository applications;
    private final LocalStorageService storage;
    private final DuplicateDetectionService duplicates;
    private final ApplicationEventPublisher events;

    public void register(DocumentVersion version) {
        var applicationId = version.getDocument().getApplicationId();
        var application = applications.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown application"));
        long institution = application.getInstitution().getId();
        try {
            duplicates.registerVersion(institution, applicationId, version.getId(),
                    storage.resolveSafePath(version.getStorageKey()), version.getFileSizeBytes());
        } catch (IOException ex) {
            throw new UncheckedIOException("Cannot fingerprint upload", ex);
        }
        events.publishEvent(new DuplicateCheckRequest(institution, version.getId()));
    }

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW, isolation = Isolation.READ_COMMITTED)
    public void afterUpload(DuplicateCheckRequest request) throws IOException {
        duplicates.detect(request);
    }
}
