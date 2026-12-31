package com.resolva.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.resolva.notification.dto.event.TicketEvent;
import com.resolva.notification.entity.Notification;
import com.resolva.notification.mapper.NotificationMapper;
import com.resolva.notification.repository.NotificationRepository;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TicketEventConsumerTest {

    @Mock
    private NotificationRepository notificationRepository;

    private NotificationService notificationService;
    private TicketEventConsumer consumer;

    @BeforeEach
    void setUp() {
        notificationService = new NotificationService(notificationRepository, new NotificationMapper());
        consumer = new TicketEventConsumer(notificationService);
    }

    @Test
    void consumePersistsNotificationForNewTicketCreatedEvent() {
        UUID eventId = UUID.randomUUID();
        UUID ticketId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        TicketEvent event = new TicketEvent(
                eventId, "TICKET_CREATED", ticketId, customerId, null, "OPEN", "Refund request", Instant.now());

        when(notificationRepository.existsByEventId(eventId)).thenReturn(false);
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        consumer.consume(event);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        Notification saved = captor.getValue();
        assertThat(saved.getEventId()).isEqualTo(eventId);
        assertThat(saved.getRecipientId()).isEqualTo(customerId);
        assertThat(saved.getMessage()).contains("Refund request");
        assertThat(saved.isRead()).isFalse();
    }

    @Test
    void consumeRoutesTicketAssignedEventToAssignedAgent() {
        UUID eventId = UUID.randomUUID();
        UUID ticketId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID agentId = UUID.randomUUID();
        TicketEvent event = new TicketEvent(
                eventId, "TICKET_ASSIGNED", ticketId, customerId, agentId, "ASSIGNED", "Order delayed", Instant.now());

        when(notificationRepository.existsByEventId(eventId)).thenReturn(false);
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        consumer.consume(event);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertThat(captor.getValue().getRecipientId()).isEqualTo(agentId);
    }

    @Test
    void consumeSkipsDuplicateEventId() {
        UUID eventId = UUID.randomUUID();
        TicketEvent event = new TicketEvent(
                eventId, "TICKET_CREATED", UUID.randomUUID(), UUID.randomUUID(), null, "OPEN", "Dup", Instant.now());
        when(notificationRepository.existsByEventId(eventId)).thenReturn(true);

        consumer.consume(event);

        verify(notificationRepository, never()).save(any());
    }
}
