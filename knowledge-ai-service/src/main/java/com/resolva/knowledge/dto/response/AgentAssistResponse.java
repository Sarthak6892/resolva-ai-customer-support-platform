package com.resolva.knowledge.dto.response;

import java.util.List;

public record AgentAssistResponse(
        String suggestedReply,
        String ticketSummary,
        String possibleCause,
        List<SourceReference> sources
) {
}
