package com.resolva.support.dto.response;

import com.resolva.support.entity.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        UUID customerId,
        String orderNumber,
        BigDecimal totalAmount,
        OrderStatus status,
        Instant estimatedDelivery,
        Instant createdAt
) {
}
