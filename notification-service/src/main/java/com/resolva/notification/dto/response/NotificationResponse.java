package com.resolva.notification.dto.response;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        UUID eventId,
        String eventType,
        UUID ticketId,
        UUID recipientId,
        String message,
        boolean read,
        Instant createdAt
) {
}
