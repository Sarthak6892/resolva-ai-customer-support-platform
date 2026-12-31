package com.resolva.knowledge.dto.response;

import com.resolva.knowledge.entity.AccessScope;
import com.resolva.knowledge.entity.DocumentStatus;
import java.time.Instant;
import java.util.UUID;

public record DocumentResponse(
        UUID id,
        String filename,
        String fileType,
        String category,
        AccessScope accessScope,
        UUID uploadedBy,
        DocumentStatus status,
        int chunkCount,
        String errorMessage,
        Instant createdAt,
        Instant updatedAt
) {
}
