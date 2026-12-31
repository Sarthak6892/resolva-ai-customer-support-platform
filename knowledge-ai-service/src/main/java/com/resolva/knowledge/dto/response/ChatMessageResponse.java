package com.resolva.knowledge.dto.response;

import com.resolva.knowledge.entity.ChatRole;
import java.time.Instant;
import java.util.UUID;

public record ChatMessageResponse(
        UUID id,
        ChatRole role,
        String content,
        Instant createdAt
) {
}
