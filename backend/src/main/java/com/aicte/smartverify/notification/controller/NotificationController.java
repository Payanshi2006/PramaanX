package com.aicte.smartverify.notification.controller;

import com.aicte.smartverify.notification.dto.NotificationInbox;
import com.aicte.smartverify.notification.service.NotificationService;
import com.aicte.smartverify.common.dto.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController @RequiredArgsConstructor @RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService service;
    public record ReadRequest(java.util.List<Long> ids) {}
    public record ReadResult(long unreadCount) {}
    @PostMapping("/read")
    public ApiResponse<ReadResult> read(@RequestBody ReadRequest request, Authentication auth) {
        return ApiResponse.success(new ReadResult(service.markRead(request == null ? null : request.ids(), auth)));
    }
    @GetMapping
    public ApiResponse<NotificationInbox> list(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, Authentication auth) {
        return ApiResponse.success(service.inbox(page, size, auth));
    }
}
