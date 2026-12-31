package com.resolva.notification.service;

import com.resolva.notification.dto.event.TicketEvent;
import com.resolva.notification.dto.response.NotificationResponse;
import com.resolva.notification.entity.Notification;
import com.resolva.notification.exception.ForbiddenOperationException;
import com.resolva.notification.exception.ResourceNotFoundException;
import com.resolva.notification.mapper.NotificationMapper;
import com.resolva.notification.repository.NotificationRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationMapper notificationMapper;

    @Transactional
    public void recordTicketEvent(TicketEvent event) {
        if (event == null || event.eventId() == null || event.ticketId() == null) {
            log.warn("Skipping malformed ticket event: {}", event);
            return;
        }
        if (notificationRepository.existsByEventId(event.eventId())) {
            log.info("Skipping duplicate ticket event eventId={}", event.eventId());
            return;
        }

        UUID recipientId = "TICKET_ASSIGNED".equals(event.eventType()) && event.assignedAgentId() != null
                ? event.assignedAgentId()
                : event.customerId();

        if (recipientId == null) {
            log.warn("Skipping ticket event with missing recipientId eventId={}", event.eventId());
            return;
        }

        String message = buildMessage(event);
        Notification notification = Notification.builder()
                .eventId(event.eventId())
                .eventType(event.eventType())
                .ticketId(event.ticketId())
                .recipientId(recipientId)
                .message(message)
                .read(false)
                .build();

        notificationRepository.save(notification);
        log.info("NOTIFICATION | event={} | ticketId={} | recipientId={} | msg={}",
                event.eventType(), event.ticketId(), recipientId, message);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> listNotifications(UUID userId, String role) {
        List<Notification> notifications = ("ADMIN".equals(role) || "SUPPORT_AGENT".equals(role))
                ? notificationRepository.findAllByOrderByCreatedAtDesc()
                : notificationRepository.findByRecipientIdOrderByCreatedAtDesc(userId);
        return notifications.stream().map(notificationMapper::toResponse).toList();
    }

    @Transactional
    public NotificationResponse markAsRead(UUID notificationId, UUID userId, String role) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));

        if (!"ADMIN".equals(role) && !userId.equals(notification.getRecipientId())) {
            throw new ForbiddenOperationException("You do not have access to this notification");
        }
        notification.setRead(true);
        return notificationMapper.toResponse(notificationRepository.save(notification));
    }

    private String buildMessage(TicketEvent event) {
        String title = event.title() != null ? event.title() : "Support ticket";
        return switch (event.eventType() != null ? event.eventType() : "TICKET_EVENT") {
            case "TICKET_CREATED" -> "Ticket created: \"%s\" (Status: %s)".formatted(title, event.status());
            case "TICKET_ASSIGNED" -> "Ticket assigned to support agent: \"%s\"".formatted(title);
            case "TICKET_STATUS_UPDATED" -> "Ticket status updated to %s for \"%s\"".formatted(event.status(), title);
            default -> "Ticket update (%s): \"%s\"".formatted(event.eventType(), title);
        };
    }
}
