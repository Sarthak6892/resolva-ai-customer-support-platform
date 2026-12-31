package com.resolva.support.dto.response;

import com.resolva.support.entity.TicketCategory;
import com.resolva.support.entity.TicketPriority;
import com.resolva.support.entity.TicketStatus;
import java.time.Instant;
import java.util.UUID;

public record TicketResponse(
        UUID id,
        UUID customerId,
        UUID assignedAgentId,
        String title,
        String description,
        TicketCategory category,
        TicketPriority priority,
        TicketStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
