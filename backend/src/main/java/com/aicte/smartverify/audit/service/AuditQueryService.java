package com.aicte.smartverify.audit.service;

import com.aicte.smartverify.activity.service.WorkspaceAccess;
import com.aicte.smartverify.audit.dto.AuditEntry;
import com.aicte.smartverify.audit.repository.AuditLogRepository;
import com.aicte.smartverify.common.dto.ActivityPage;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor
public class AuditQueryService {
    private final AuditLogRepository logs;
    private final WorkspaceAccess access;
    @Transactional(readOnly = true)
    public ActivityPage<AuditEntry> list(Long applicationId, int page, int size, Authentication auth) {
        var request = ActivityPage.request(page, size);
        access.requireApplication(applicationId, access.currentUser(auth));
        return ActivityPage.from(logs.findByApplicationIdOrderByCreatedAtDescIdDesc(applicationId, request).map(AuditEntry::from));
    }
}
