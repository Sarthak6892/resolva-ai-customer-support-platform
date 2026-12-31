package com.resolva.support.controller;

import com.resolva.support.dto.request.AssignTicketRequest;
import com.resolva.support.dto.request.CreateTicketMessageRequest;
import com.resolva.support.dto.request.CreateTicketRequest;
import com.resolva.support.dto.request.UpdateTicketRequest;
import com.resolva.support.dto.request.UpdateTicketStatusRequest;
import com.resolva.support.dto.response.PageResponse;
import com.resolva.support.dto.response.TicketMessageResponse;
import com.resolva.support.dto.response.TicketResponse;
import com.resolva.support.entity.TicketStatus;
import com.resolva.support.service.TicketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
@Tag(name = "Tickets", description = "Support ticket lifecycle and messaging endpoints")
public class TicketController {

    private final TicketService ticketService;

    @PostMapping
    @Operation(summary = "Create a support ticket")
    public ResponseEntity<TicketResponse> createTicket(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateTicketRequest request) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.status(HttpStatus.CREATED).body(ticketService.createTicket(userId, request));
    }

    @GetMapping
    @Operation(summary = "List tickets accessible to the authenticated user")
    public PageResponse<TicketResponse> listTickets(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        UUID userId = UUID.fromString(jwt.getSubject());
        String role = jwt.getClaimAsString("role");
        return ticketService.listTickets(userId, role, status, page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get ticket details")
    public TicketResponse getTicket(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return ticketService.getTicket(id, UUID.fromString(jwt.getSubject()), jwt.getClaimAsString("role"));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update ticket fields")
    public TicketResponse updateTicket(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateTicketRequest request) {
        return ticketService.updateTicket(id, UUID.fromString(jwt.getSubject()), jwt.getClaimAsString("role"), request);
    }

    @PatchMapping("/{id}/assign")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Assign a support agent to a ticket (ADMIN only)")
    public TicketResponse assignTicket(
            @PathVariable UUID id,
            @Valid @RequestBody AssignTicketRequest request) {
        return ticketService.assignTicket(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT_AGENT')")
    @Operation(summary = "Update ticket status (ADMIN or assigned SUPPORT_AGENT)")
    public TicketResponse updateStatus(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateTicketStatusRequest request) {
        return ticketService.updateStatus(id, UUID.fromString(jwt.getSubject()), jwt.getClaimAsString("role"), request);
    }

    @PostMapping("/{id}/messages")
    @Operation(summary = "Add a message to a ticket")
    public ResponseEntity<TicketMessageResponse> addMessage(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateTicketMessageRequest request) {
        TicketMessageResponse created = ticketService.addMessage(
                id, UUID.fromString(jwt.getSubject()), jwt.getClaimAsString("role"), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{id}/messages")
    @Operation(summary = "Get all messages for a ticket")
    public List<TicketMessageResponse> getMessages(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return ticketService.getMessages(id, UUID.fromString(jwt.getSubject()), jwt.getClaimAsString("role"));
    }
}
