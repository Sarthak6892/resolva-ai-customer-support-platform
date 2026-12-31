package com.resolva.knowledge.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AgentAssistRequest(
        @NotBlank(message = "Ticket title is required")
        @Size(max = 200)
        String ticketTitle,

        @NotBlank(message = "Ticket description is required")
        @Size(max = 5000)
        String ticketDescription,

        @Size(max = 4000)
        String conversationSummary,

        @Size(max = 1000)
        String agentQuestion
) {
}
