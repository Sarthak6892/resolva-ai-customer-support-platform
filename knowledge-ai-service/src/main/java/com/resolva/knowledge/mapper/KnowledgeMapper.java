package com.resolva.knowledge.mapper;

import com.resolva.knowledge.dto.response.ChatMessageResponse;
import com.resolva.knowledge.dto.response.ConversationDetailResponse;
import com.resolva.knowledge.dto.response.ConversationSummaryResponse;
import com.resolva.knowledge.dto.response.DocumentResponse;
import com.resolva.knowledge.entity.ChatMessage;
import com.resolva.knowledge.entity.Conversation;
import com.resolva.knowledge.entity.KnowledgeDocument;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class KnowledgeMapper {

    public DocumentResponse toDocumentResponse(KnowledgeDocument doc) {
        return new DocumentResponse(
                doc.getId(),
                doc.getFilename(),
                doc.getFileType(),
                doc.getCategory(),
                doc.getAccessScope(),
                doc.getUploadedBy(),
                doc.getStatus(),
                doc.getChunkCount(),
                doc.getErrorMessage(),
                doc.getCreatedAt(),
                doc.getUpdatedAt()
        );
    }

    public ConversationSummaryResponse toConversationSummary(Conversation conversation) {
        return new ConversationSummaryResponse(
                conversation.getId(),
                conversation.getTitle(),
                conversation.getCreatedAt(),
                conversation.getUpdatedAt()
        );
    }

    public ChatMessageResponse toMessageResponse(ChatMessage message) {
        return new ChatMessageResponse(
                message.getId(),
                message.getRole(),
                message.getContent(),
                message.getCreatedAt()
        );
    }

    public ConversationDetailResponse toConversationDetail(Conversation conversation, List<ChatMessage> messages) {
        return new ConversationDetailResponse(
                conversation.getId(),
                conversation.getTitle(),
                conversation.getCreatedAt(),
                conversation.getUpdatedAt(),
                messages.stream().map(this::toMessageResponse).toList()
        );
    }
}
