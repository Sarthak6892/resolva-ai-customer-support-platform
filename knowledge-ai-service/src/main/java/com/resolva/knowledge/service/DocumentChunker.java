package com.resolva.knowledge.service;

import com.resolva.knowledge.entity.AccessScope;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class DocumentChunker {

    private final int chunkSizeWords;
    private final int overlapWords;

    public DocumentChunker(
            @Value("${app.rag.chunk-size-tokens:800}") int chunkSizeTokens,
            @Value("${app.rag.chunk-overlap-tokens:100}") int chunkOverlapTokens) {
        this.chunkSizeWords = Math.max(chunkSizeTokens, 50);
        this.overlapWords = Math.min(Math.max(chunkOverlapTokens, 0), this.chunkSizeWords / 2);
    }

    public List<Document> chunk(UUID documentId, String filename, String category, AccessScope accessScope, String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        String[] words = text.trim().split("\\s+");
        if (words.length == 0) {
            return List.of();
        }

        List<Document> chunks = new ArrayList<>();
        int step = Math.max(chunkSizeWords - overlapWords, 1);
        int index = 0;
        int chunkIndex = 0;

        while (index < words.length) {
            int end = Math.min(index + chunkSizeWords, words.length);
            StringBuilder sb = new StringBuilder();
            for (int i = index; i < end; i++) {
                if (i > index) {
                    sb.append(' ');
                }
                sb.append(words[i]);
            }

            Map<String, Object> metadata = new HashMap<>();
            metadata.put("documentId", documentId.toString());
            metadata.put("filename", filename);
            metadata.put("chunkIndex", chunkIndex);
            metadata.put("category", category);
            metadata.put("accessScope", accessScope.name());

            chunks.add(new Document(sb.toString(), metadata));
            chunkIndex++;

            if (end >= words.length) {
                break;
            }
            index += step;
        }
        return chunks;
    }
}
