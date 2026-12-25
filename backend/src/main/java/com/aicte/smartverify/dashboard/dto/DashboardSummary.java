package com.aicte.smartverify.dashboard.dto;

import java.util.Map;

public record DashboardSummary(long applications, long documents, long unreadNotifications,
                               Map<String, Long> applicationStatusCounts, Map<String, Long> documentStatusCounts) {}
