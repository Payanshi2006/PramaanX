package com.aicte.smartverify.audit.service;

import com.aicte.smartverify.activity.service.WorkspaceAccess;
import com.aicte.smartverify.audit.entity.*;
import com.aicte.smartverify.audit.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor
public class AuditService {
    private final AuditLogRepository logs;
    private final WorkspaceAccess access;

    // Backend-only entry point. Actor identity is never accepted from a request DTO.
    @Transactional
    public AuditLog log(Long applicationId, AuditAction action, String summary, Authentication auth) {
        var actor = access.currentUser(auth);
        access.requireApplication(applicationId, actor);
        if (action == null || summary == null || summary.isBlank() || summary.length() > 500)
            throw new IllegalArgumentException("An action and summary of up to 500 characters are required");
        return logs.save(AuditLog.builder().applicationId(applicationId).actorUserId(actor.getId())
                .actorName(actor.getFullName()).action(action).summary(summary.strip()).build());
    }
}
