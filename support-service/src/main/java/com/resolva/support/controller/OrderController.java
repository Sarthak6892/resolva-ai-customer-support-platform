package com.resolva.support.controller;

import com.resolva.support.dto.response.OrderResponse;
import com.resolva.support.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Tag(name = "Orders", description = "Simulated order lookup endpoints")
public class OrderController {

    private final OrderService orderService;

    @GetMapping
    @Operation(summary = "List orders accessible to the authenticated user")
    public List<OrderResponse> listOrders(@AuthenticationPrincipal Jwt jwt) {
        return orderService.listOrders(UUID.fromString(jwt.getSubject()), jwt.getClaimAsString("role"));
    }

    @GetMapping("/{orderNumber}")
    @Operation(summary = "Get order details by order number")
    public OrderResponse getByOrderNumber(@PathVariable String orderNumber, @AuthenticationPrincipal Jwt jwt) {
        return orderService.getByOrderNumber(orderNumber, UUID.fromString(jwt.getSubject()), jwt.getClaimAsString("role"));
    }
}
