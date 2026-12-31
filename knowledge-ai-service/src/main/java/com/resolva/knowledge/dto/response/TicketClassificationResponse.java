package com.resolva.knowledge.dto.response;

public record TicketClassificationResponse(
        String category,
        String priority,
        String summary
) {
}
