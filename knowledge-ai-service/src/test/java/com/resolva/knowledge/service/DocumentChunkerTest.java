package com.resolva.knowledge.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.resolva.knowledge.entity.AccessScope;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

class DocumentChunkerTest {

    @Test
    void chunkSplitsLongTextWithOverlapAndPreservesMetadata() {
        DocumentChunker chunker = new DocumentChunker(60, 15);
        UUID docId = UUID.randomUUID();
        StringBuilder text = new StringBuilder();
        for (int i = 1; i <= 140; i++) {
            text.append("word").append(i).append(' ');
        }

        List<Document> chunks = chunker.chunk(docId, "refund-policy.txt", "REFUND", AccessScope.PUBLIC, text.toString());

        assertThat(chunks.size()).isGreaterThanOrEqualTo(3);
        for (int i = 0; i < chunks.size(); i++) {
            Document chunk = chunks.get(i);
            assertThat(chunk.getMetadata())
                    .containsEntry("documentId", docId.toString())
                    .containsEntry("filename", "refund-policy.txt")
                    .containsEntry("chunkIndex", i)
                    .containsEntry("category", "REFUND")
                    .containsEntry("accessScope", "PUBLIC");
        }
        // Verify overlap between chunk 0 tail and chunk 1 head
        assertThat(chunks.get(0).getText()).contains("word50");
        assertThat(chunks.get(1).getText()).contains("word50");
    }

    @Test
    void chunkReturnsEmptyListForBlankInput() {
        DocumentChunker chunker = new DocumentChunker(800, 100);
        assertThat(chunker.chunk(UUID.randomUUID(), "empty.txt", "GENERAL", AccessScope.PUBLIC, "   ")).isEmpty();
    }
}
