package com.resolva.support.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTicketMessageRequest(
        @NotBlank(message = "Message content is required")
        @Size(max = 4000, message = "Message must not exceed 4000 characters")
        String message
) {
}
