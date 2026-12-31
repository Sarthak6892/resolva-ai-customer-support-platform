package com.resolva.knowledge.dto.response;

import java.util.UUID;

public record SourceReference(
        UUID documentId,
        String filename
) {
}
