package com.resolva.knowledge.service;

import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SupportAssistantTools {

    private static final Pattern ORDER_NUMBER_PATTERN = Pattern.compile("^[A-Za-z0-9-]{3,32}$");

    private final SupportServiceClient supportServiceClient;

    @Tool(description = "Retrieve the current status and estimated delivery date of an order belonging to the authenticated user by its order number (e.g., ORD-1001).")
    public Object getOrderStatus(
            @ToolParam(description = "The order number such as ORD-1001") String orderNumber) {
        if (!isValidOrderNumber(orderNumber)) {
            return Map.of("error", "Invalid order number format");
        }
        Object result = supportServiceClient.getOrderByNumber(orderNumber.trim().toUpperCase());
        if (result instanceof Map<?, ?> map && map.containsKey("status") && !map.containsKey("error")) {
            return Map.of(
                    "orderNumber", String.valueOf(map.get("orderNumber")),
                    "status", String.valueOf(map.get("status")),
                    "estimatedDelivery", String.valueOf(map.get("estimatedDelivery"))
            );
        }
        return result;
    }

    @Tool(description = "Retrieve full order details (order number, total amount, status, estimated delivery, created date) for an authorized order.")
    public Object getOrderDetails(
            @ToolParam(description = "The order number such as ORD-1001") String orderNumber) {
        if (!isValidOrderNumber(orderNumber)) {
            return Map.of("error", "Invalid order number format");
        }
        return supportServiceClient.getOrderByNumber(orderNumber.trim().toUpperCase());
    }

    @Tool(description = "Retrieve the status and details of a specific support ticket by its UUID for the authenticated user.")
    public Object getTicketStatus(
            @ToolParam(description = "The UUID of the support ticket") String ticketId) {
        if (ticketId == null || ticketId.isBlank()) {
            return Map.of("error", "Ticket ID is required");
        }
        try {
            UUID parsed = UUID.fromString(ticketId.trim());
            return supportServiceClient.getTicketById(parsed.toString());
        } catch (IllegalArgumentException ex) {
            return Map.of("error", "Ticket ID must be a valid UUID");
        }
    }

    @Tool(description = "List recent support tickets accessible to the currently authenticated user.")
    public Object getCustomerTickets() {
        return supportServiceClient.getCustomerTickets();
    }

    private boolean isValidOrderNumber(String orderNumber) {
        return orderNumber != null && ORDER_NUMBER_PATTERN.matcher(orderNumber.trim()).matches();
    }
}
