package com.resolva.support.service;

import com.resolva.support.dto.response.OrderResponse;
import com.resolva.support.entity.Order;
import com.resolva.support.exception.ForbiddenOperationException;
import com.resolva.support.exception.ResourceNotFoundException;
import com.resolva.support.mapper.SupportMapper;
import com.resolva.support.repository.OrderRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final SupportMapper supportMapper;

    @Transactional(readOnly = true)
    public List<OrderResponse> listOrders(UUID userId, String role) {
        List<Order> orders = ("ADMIN".equals(role) || "SUPPORT_AGENT".equals(role))
                ? orderRepository.findAll()
                : orderRepository.findByCustomerIdOrderByCreatedAtDesc(userId);
        return orders.stream().map(supportMapper::toOrderResponse).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getByOrderNumber(String orderNumber, UUID userId, String role) {
        Order order = orderRepository.findByOrderNumberIgnoreCase(orderNumber.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderNumber));

        if (!"ADMIN".equals(role) && !"SUPPORT_AGENT".equals(role) && !userId.equals(order.getCustomerId())) {
            throw new ForbiddenOperationException("You do not have access to this order");
        }
        return supportMapper.toOrderResponse(order);
    }
}
