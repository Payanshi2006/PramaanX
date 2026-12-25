package com.aicte.smartverify.dashboard.service;

import com.aicte.smartverify.activity.service.WorkspaceAccess;
import com.aicte.smartverify.application.entity.ApplicationStatus;
import com.aicte.smartverify.document.entity.DocumentStatus;
import com.aicte.smartverify.document.repository.DocumentRepository;
import com.aicte.smartverify.notification.repository.NotificationRepository;
import com.aicte.smartverify.dashboard.dto.DashboardSummary;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor
public class DashboardService {
    private final WorkspaceAccess access;
    private final DocumentRepository documents;
    private final NotificationRepository notifications;

    @Transactional(readOnly = true)
    public DashboardSummary summary(Authentication auth) {
        var user = access.currentUser(auth);
        var apps = access.visibleApplications(user);
        var appCounts = new LinkedHashMap<String, Long>();
        for (var status : ApplicationStatus.values()) appCounts.put(status.name(), 0L);
        apps.forEach(app -> appCounts.merge(app.getStatus().name(), 1L, Long::sum));
        var docCounts = new LinkedHashMap<String, Long>();
        for (var status : DocumentStatus.values()) docCounts.put(status.name(), 0L);
        var ids = apps.stream().map(app -> app.getId()).toList();
        // Match M2's document access policy: reviewers see all, others only their uploads.
        var docs = ids.isEmpty() ? List.<com.aicte.smartverify.document.entity.Document>of()
                : documents.findByApplicationIdIn(ids).stream()
                    .filter(doc -> access.isReviewer(user) || user.getId().equals(doc.getUploadedBy())).toList();
        docs.forEach(doc -> docCounts.merge(doc.getStatus().name(), 1L, Long::sum));
        return new DashboardSummary(apps.size(), docs.size(), notifications.countByRecipientIdAndReadAtIsNull(user.getId()), appCounts, docCounts);
    }
}
