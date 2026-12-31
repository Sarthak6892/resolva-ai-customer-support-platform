package com.resolva.notification.controller;

import com.resolva.notification.dto.response.NotificationResponse;
import com.resolva.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "Kafka-generated ticket notifications")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    @Operation(summary = "List notifications visible to the current user")
    public List<NotificationResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return notificationService.listNotifications(
                UUID.fromString(jwt.getSubject()),
                jwt.getClaimAsString("role")
        );
    }

    @PatchMapping("/{id}/read")
    @Operation(summary = "Mark a notification as read")
    public NotificationResponse markRead(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return notificationService.markAsRead(
                id,
                UUID.fromString(jwt.getSubject()),
                jwt.getClaimAsString("role")
        );
    }
}
