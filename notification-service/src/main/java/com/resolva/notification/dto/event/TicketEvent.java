package com.resolva.notification.dto.event;

import java.time.Instant;
import java.util.UUID;

public record TicketEvent(
        UUID eventId,
        String eventType,
        UUID ticketId,
        UUID customerId,
        UUID assignedAgentId,
        String status,
        String title,
        Instant timestamp
) {
}
