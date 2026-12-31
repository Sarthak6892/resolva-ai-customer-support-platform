package com.resolva.auth.dto.request;

import jakarta.validation.constraints.NotNull;

public record UpdateUserStatusRequest(
        @NotNull(message = "Enabled flag is required")
        Boolean enabled
) {
}
