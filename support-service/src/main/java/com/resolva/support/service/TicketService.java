package com.resolva.support.service;

import com.resolva.support.dto.request.AssignTicketRequest;
import com.resolva.support.dto.request.CreateTicketMessageRequest;
import com.resolva.support.dto.request.CreateTicketRequest;
import com.resolva.support.dto.request.UpdateTicketRequest;
import com.resolva.support.dto.request.UpdateTicketStatusRequest;
import com.resolva.support.dto.response.PageResponse;
import com.resolva.support.dto.response.TicketMessageResponse;
import com.resolva.support.dto.response.TicketResponse;
import com.resolva.support.entity.SenderType;
import com.resolva.support.entity.Ticket;
import com.resolva.support.entity.TicketCategory;
import com.resolva.support.entity.TicketMessage;
import com.resolva.support.entity.TicketPriority;
import com.resolva.support.entity.TicketStatus;
import com.resolva.support.exception.ForbiddenOperationException;
import com.resolva.support.exception.ResourceNotFoundException;
import com.resolva.support.mapper.SupportMapper;
import com.resolva.support.repository.TicketMessageRepository;
import com.resolva.support.repository.TicketRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TicketService {

    private final TicketRepository ticketRepository;
    private final TicketMessageRepository ticketMessageRepository;
    private final TicketEventProducer ticketEventProducer;
    private final SupportMapper supportMapper;

    @Transactional
    public TicketResponse createTicket(UUID userId, CreateTicketRequest request) {
        Ticket ticket = Ticket.builder()
                .customerId(userId)
                .title(request.title().trim())
                .description(request.description().trim())
                .category(request.category() != null ? request.category() : TicketCategory.GENERAL)
                .priority(request.priority() != null ? request.priority() : TicketPriority.MEDIUM)
                .status(TicketStatus.OPEN)
                .build();

        Ticket saved = ticketRepository.save(ticket);
        ticketEventProducer.publish(
                "TICKET_CREATED",
                saved.getId(),
                saved.getCustomerId(),
                saved.getAssignedAgentId(),
                saved.getStatus().name(),
                saved.getTitle()
        );
        return supportMapper.toTicketResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<TicketResponse> listTickets(UUID userId, String role, TicketStatus status, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 0);
        PageRequest pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<Ticket> result;
        if ("ADMIN".equals(role)) {
            result = status != null
                    ? ticketRepository.findByStatus(status, pageable)
                    : ticketRepository.findAll(pageable);
        } else if ("SUPPORT_AGENT".equals(role)) {
            result = status != null
                    ? ticketRepository.findByAssignedAgentIdAndStatus(userId, status, pageable)
                    : ticketRepository.findByAssignedAgentId(userId, pageable);
        } else {
            result = status != null
                    ? ticketRepository.findByCustomerIdAndStatus(userId, status, pageable)
                    : ticketRepository.findByCustomerId(userId, pageable);
        }
        return PageResponse.from(result.map(supportMapper::toTicketResponse));
    }

    @Transactional(readOnly = true)
    public TicketResponse getTicket(UUID ticketId, UUID userId, String role) {
        Ticket ticket = findTicketAndVerifyAccess(ticketId, userId, role);
        return supportMapper.toTicketResponse(ticket);
    }

    @Transactional
    public TicketResponse updateTicket(UUID ticketId, UUID userId, String role, UpdateTicketRequest request) {
        Ticket ticket = findTicketAndVerifyAccess(ticketId, userId, role);
        if (request.title() != null && !request.title().isBlank()) {
            ticket.setTitle(request.title().trim());
        }
        if (request.description() != null && !request.description().isBlank()) {
            ticket.setDescription(request.description().trim());
        }
        if (request.category() != null) {
            ticket.setCategory(request.category());
        }
        if (request.priority() != null) {
            ticket.setPriority(request.priority());
        }
        return supportMapper.toTicketResponse(ticketRepository.save(ticket));
    }

    @Transactional
    public TicketResponse assignTicket(UUID ticketId, AssignTicketRequest request) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        ticket.setAssignedAgentId(request.agentId());
        if (ticket.getStatus() == TicketStatus.OPEN) {
            ticket.setStatus(TicketStatus.ASSIGNED);
        }
        Ticket saved = ticketRepository.save(ticket);
        ticketEventProducer.publish(
                "TICKET_ASSIGNED",
                saved.getId(),
                saved.getCustomerId(),
                saved.getAssignedAgentId(),
                saved.getStatus().name(),
                saved.getTitle()
        );
        return supportMapper.toTicketResponse(saved);
    }

    @Transactional
    public TicketResponse updateStatus(UUID ticketId, UUID userId, String role, UpdateTicketStatusRequest request) {
        if ("CUSTOMER".equals(role)) {
            throw new ForbiddenOperationException("Customers cannot change ticket status");
        }
        Ticket ticket = findTicketAndVerifyAccess(ticketId, userId, role);
        ticket.setStatus(request.status());
        Ticket saved = ticketRepository.save(ticket);
        ticketEventProducer.publish(
                "TICKET_STATUS_UPDATED",
                saved.getId(),
                saved.getCustomerId(),
                saved.getAssignedAgentId(),
                saved.getStatus().name(),
                saved.getTitle()
        );
        return supportMapper.toTicketResponse(saved);
    }

    @Transactional
    public TicketMessageResponse addMessage(UUID ticketId, UUID userId, String role, CreateTicketMessageRequest request) {
        Ticket ticket = findTicketAndVerifyAccess(ticketId, userId, role);
        SenderType senderType = SenderType.valueOf(role);
        TicketMessage msg = TicketMessage.builder()
                .ticket(ticket)
                .senderId(userId)
                .senderType(senderType)
                .message(request.message().trim())
                .build();
        return supportMapper.toMessageResponse(ticketMessageRepository.save(msg));
    }

    @Transactional(readOnly = true)
    public List<TicketMessageResponse> getMessages(UUID ticketId, UUID userId, String role) {
        findTicketAndVerifyAccess(ticketId, userId, role);
        return ticketMessageRepository.findByTicketIdOrderByCreatedAtAsc(ticketId)
                .stream()
                .map(supportMapper::toMessageResponse)
                .toList();
    }

    private Ticket findTicketAndVerifyAccess(UUID ticketId, UUID userId, String role) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        if ("ADMIN".equals(role)) {
            return ticket;
        }
        if ("SUPPORT_AGENT".equals(role) && userId.equals(ticket.getAssignedAgentId())) {
            return ticket;
        }
        if ("CUSTOMER".equals(role) && userId.equals(ticket.getCustomerId())) {
            return ticket;
        }
        throw new ForbiddenOperationException("You do not have access to this ticket");
    }
}
