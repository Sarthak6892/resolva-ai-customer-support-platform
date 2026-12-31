package com.resolva.notification.service;

import com.resolva.notification.dto.event.TicketEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class TicketEventConsumer {

    private final NotificationService notificationService;

    @KafkaListener(
            topics = "${app.kafka.ticket-topic}",
            groupId = "${app.kafka.consumer-group}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(TicketEvent event) {
        log.info("Consumed Kafka ticket event eventId={} eventType={} ticketId={}",
                event != null ? event.eventId() : null,
                event != null ? event.eventType() : null,
                event != null ? event.ticketId() : null);
        notificationService.recordTicketEvent(event);
    }
}
