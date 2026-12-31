package com.resolva.knowledge.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.resolva.knowledge.dto.response.TicketClassificationResponse;
import com.resolva.knowledge.mapper.KnowledgeMapper;
import com.resolva.knowledge.repository.ChatMessageRepository;
import com.resolva.knowledge.repository.ConversationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;

@ExtendWith(MockitoExtension.class)
class ChatServiceClassificationTest {

    @Mock
    private ChatClient chatClient;

    @Mock
    private RagService ragService;

    @Mock
    private SupportAssistantTools supportAssistantTools;

    @Mock
    private ConversationRepository conversationRepository;

    @Mock
    private ChatMessageRepository chatMessageRepository;

    private ChatService chatService;

    @BeforeEach
    void setUp() {
        chatService = new ChatService(
                chatClient,
                ragService,
                supportAssistantTools,
                conversationRepository,
                chatMessageRepository,
                new KnowledgeMapper(),
                new ObjectMapper(),
                10
        );
    }

    @Test
    void parseClassificationAcceptsValidJson() {
        String raw = "{\"category\":\"PAYMENT\",\"priority\":\"HIGH\",\"summary\":\"Duplicate payment deduction\"}";

        TicketClassificationResponse result = chatService.parseClassification(raw);

        assertThat(result.category()).isEqualTo("PAYMENT");
        assertThat(result.priority()).isEqualTo("HIGH");
        assertThat(result.summary()).isEqualTo("Duplicate payment deduction");
    }

    @Test
    void parseClassificationStripsMarkdownFences() {
        String raw = "```json\n{\"category\":\"REFUND\",\"priority\":\"MEDIUM\",\"summary\":\"Refund inquiry\"}\n```";

        TicketClassificationResponse result = chatService.parseClassification(raw);

        assertThat(result.category()).isEqualTo("REFUND");
        assertThat(result.priority()).isEqualTo("MEDIUM");
    }

    @Test
    void parseClassificationFallsBackForInvalidEnumValues() {
        String raw = "{\"category\":\"UNKNOWN_CAT\",\"priority\":\"CRITICAL_INVALID\",\"summary\":\"Needs triage\"}";

        TicketClassificationResponse result = chatService.parseClassification(raw);

        assertThat(result.category()).isEqualTo("GENERAL");
        assertThat(result.priority()).isEqualTo("MEDIUM");
        assertThat(result.summary()).isEqualTo("Needs triage");
    }

    @Test
    void parseClassificationFallsBackForMalformedJson() {
        TicketClassificationResponse result = chatService.parseClassification("not valid json");

        assertThat(result.category()).isEqualTo("GENERAL");
        assertThat(result.priority()).isEqualTo("MEDIUM");
    }
}
