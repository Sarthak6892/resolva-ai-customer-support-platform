package com.resolva.knowledge.controller;

import com.resolva.knowledge.dto.request.AgentAssistRequest;
import com.resolva.knowledge.dto.request.ChatRequest;
import com.resolva.knowledge.dto.request.ClassifyTicketRequest;
import com.resolva.knowledge.dto.response.AgentAssistResponse;
import com.resolva.knowledge.dto.response.ChatResponse;
import com.resolva.knowledge.dto.response.ConversationDetailResponse;
import com.resolva.knowledge.dto.response.ConversationSummaryResponse;
import com.resolva.knowledge.dto.response.TicketClassificationResponse;
import com.resolva.knowledge.service.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@Tag(name = "AI Assistant", description = "RAG chat, ticket classification, agent assist, and conversations")
public class AiController {

    private final ChatService chatService;

    @PostMapping("/chat")
    @Operation(summary = "Send a message to the Resolva AI Assistant")
    public ChatResponse chat(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ChatRequest request) {
        return chatService.chat(UUID.fromString(jwt.getSubject()), jwt.getClaimAsString("role"), request);
    }

    @PostMapping("/classify-ticket")
    @Operation(summary = "Recommend category, priority, and summary for a ticket")
    public TicketClassificationResponse classifyTicket(@Valid @RequestBody ClassifyTicketRequest request) {
        return chatService.classifyTicket(request);
    }

    @PostMapping("/agent-assist")
    @PreAuthorize("hasAnyRole('SUPPORT_AGENT', 'ADMIN')")
    @Operation(summary = "Generate policy-grounded reply suggestion for support agents")
    public AgentAssistResponse agentAssist(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AgentAssistRequest request) {
        return chatService.assistAgent(jwt.getClaimAsString("role"), request);
    }

    @GetMapping("/conversations")
    @Operation(summary = "List authenticated user's conversations")
    public List<ConversationSummaryResponse> listConversations(@AuthenticationPrincipal Jwt jwt) {
        return chatService.listConversations(UUID.fromString(jwt.getSubject()));
    }

    @GetMapping("/conversations/{id}")
    @Operation(summary = "Get conversation history by ID")
    public ConversationDetailResponse getConversation(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return chatService.getConversation(UUID.fromString(jwt.getSubject()), id);
    }

    @DeleteMapping("/conversations/{id}")
    @Operation(summary = "Delete an owned conversation")
    public ResponseEntity<Void> deleteConversation(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        chatService.deleteConversation(UUID.fromString(jwt.getSubject()), id);
        return ResponseEntity.noContent().build();
    }
}
