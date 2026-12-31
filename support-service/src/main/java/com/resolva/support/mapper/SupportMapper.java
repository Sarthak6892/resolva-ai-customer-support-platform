package com.resolva.support.mapper;

import com.resolva.support.dto.response.OrderResponse;
import com.resolva.support.dto.response.TicketMessageResponse;
import com.resolva.support.dto.response.TicketResponse;
import com.resolva.support.entity.Order;
import com.resolva.support.entity.Ticket;
import com.resolva.support.entity.TicketMessage;
import org.springframework.stereotype.Component;

@Component
public class SupportMapper {

    public TicketResponse toTicketResponse(Ticket ticket) {
        return new TicketResponse(
                ticket.getId(),
                ticket.getCustomerId(),
                ticket.getAssignedAgentId(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getCategory(),
                ticket.getPriority(),
                ticket.getStatus(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt()
        );
    }

    public TicketMessageResponse toMessageResponse(TicketMessage message) {
        return new TicketMessageResponse(
                message.getId(),
                message.getTicket().getId(),
                message.getSenderId(),
                message.getSenderType(),
                message.getMessage(),
                message.getCreatedAt()
        );
    }

    public OrderResponse toOrderResponse(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getCustomerId(),
                order.getOrderNumber(),
                order.getTotalAmount(),
                order.getStatus(),
                order.getEstimatedDelivery(),
                order.getCreatedAt()
        );
    }
}
