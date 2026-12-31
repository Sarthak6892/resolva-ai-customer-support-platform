package com.resolva.support.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.resolva.support.dto.request.AssignTicketRequest;
import com.resolva.support.dto.request.CreateTicketRequest;
import com.resolva.support.dto.request.UpdateTicketStatusRequest;
import com.resolva.support.dto.response.TicketResponse;
import com.resolva.support.entity.Ticket;
import com.resolva.support.entity.TicketCategory;
import com.resolva.support.entity.TicketPriority;
import com.resolva.support.entity.TicketStatus;
import com.resolva.support.exception.ForbiddenOperationException;
import com.resolva.support.mapper.SupportMapper;
import com.resolva.support.repository.TicketMessageRepository;
import com.resolva.support.repository.TicketRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private TicketMessageRepository ticketMessageRepository;

    @Mock
    private TicketEventProducer ticketEventProducer;

    private TicketService ticketService;

    @BeforeEach
    void setUp() {
        ticketService = new TicketService(ticketRepository, ticketMessageRepository, ticketEventProducer, new SupportMapper());
    }

    @Test
    void createTicketPersistsAndPublishesKafkaEvent() {
        UUID customerId = UUID.randomUUID();
        UUID ticketId = UUID.randomUUID();
        CreateTicketRequest request = new CreateTicketRequest(
                "Duplicate payment charge",
                "My credit card was charged twice for order ORD-1001.",
                TicketCategory.PAYMENT,
                TicketPriority.HIGH
        );

        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> {
            Ticket t = inv.getArgument(0);
            t.setId(ticketId);
            t.setCreatedAt(Instant.now());
            t.setUpdatedAt(Instant.now());
            return t;
        });

        TicketResponse response = ticketService.createTicket(customerId, request);

        assertThat(response.id()).isEqualTo(ticketId);
        assertThat(response.status()).isEqualTo(TicketStatus.OPEN);
        assertThat(response.customerId()).isEqualTo(customerId);
        verify(ticketEventProducer).publish(
                eq("TICKET_CREATED"), eq(ticketId), eq(customerId), eq(null), eq("OPEN"), eq("Duplicate payment charge"));
    }

    @Test
    void getTicketRejectsDifferentCustomer() {
        UUID ownerId = UUID.randomUUID();
        UUID otherCustomerId = UUID.randomUUID();
        UUID ticketId = UUID.randomUUID();

        Ticket ticket = Ticket.builder()
                .id(ticketId)
                .customerId(ownerId)
                .title("Private ticket")
                .description("Only owner should view this")
                .category(TicketCategory.ACCOUNT)
                .priority(TicketPriority.LOW)
                .status(TicketStatus.OPEN)
                .build();
        when(ticketRepository.findById(ticketId)).thenReturn(Optional.of(ticket));

        assertThatThrownBy(() -> ticketService.getTicket(ticketId, otherCustomerId, "CUSTOMER"))
                .isInstanceOf(ForbiddenOperationException.class);
    }

    @Test
    void assignTicketMovesOpenTicketToAssigned() {
        UUID ticketId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID agentId = UUID.randomUUID();

        Ticket ticket = Ticket.builder()
                .id(ticketId)
                .customerId(customerId)
                .title("Order delayed")
                .description("Shipment past ETA")
                .category(TicketCategory.DELIVERY)
                .priority(TicketPriority.MEDIUM)
                .status(TicketStatus.OPEN)
                .build();
        when(ticketRepository.findById(ticketId)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        TicketResponse response = ticketService.assignTicket(ticketId, new AssignTicketRequest(agentId));

        assertThat(response.assignedAgentId()).isEqualTo(agentId);
        assertThat(response.status()).isEqualTo(TicketStatus.ASSIGNED);
        verify(ticketEventProducer).publish(
                eq("TICKET_ASSIGNED"), eq(ticketId), eq(customerId), eq(agentId), eq("ASSIGNED"), eq("Order delayed"));
    }

    @Test
    void updateStatusRejectsCustomerRole() {
        assertThatThrownBy(() -> ticketService.updateStatus(
                UUID.randomUUID(), UUID.randomUUID(), "CUSTOMER", new UpdateTicketStatusRequest(TicketStatus.RESOLVED)))
                .isInstanceOf(ForbiddenOperationException.class);
    }
}
