package com.resolva.support.service;

import com.resolva.support.dto.event.TicketEvent;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class TicketEventProducer {

    private final KafkaTemplate<String, TicketEvent> kafkaTemplate;

    @Value("${app.kafka.ticket-topic}")
    private String ticketTopic;

    public void publish(String eventType, UUID ticketId, UUID customerId, UUID assignedAgentId, String status, String title) {
        TicketEvent event = new TicketEvent(
                UUID.randomUUID(),
                eventType,
                ticketId,
                customerId,
                assignedAgentId,
                status,
                title,
                Instant.now()
        );
        try {
            kafkaTemplate.send(ticketTopic, ticketId.toString(), event)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to publish {} for ticketId={}: {}", eventType, ticketId, ex.getMessage());
                        } else {
                            log.info("Published {} for ticketId={} to topic={}", eventType, ticketId, ticketTopic);
                        }
                    });
        } catch (Exception ex) {
            log.error("Kafka unavailable while publishing {} for ticketId={}: {}", eventType, ticketId, ex.getMessage());
        }
    }
}
