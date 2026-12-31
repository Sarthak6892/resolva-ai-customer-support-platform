package com.resolva.support.dto.response;

import com.resolva.support.entity.SenderType;
import java.time.Instant;
import java.util.UUID;

public record TicketMessageResponse(
        UUID id,
        UUID ticketId,
        UUID senderId,
        SenderType senderType,
        String message,
        Instant createdAt
) {
}
