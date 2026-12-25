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
    @GetMapping
    public ApiResponse<NotificationInbox> list(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, Authentication auth) {
        return ApiResponse.success(service.inbox(page, size, auth));
    }
}
