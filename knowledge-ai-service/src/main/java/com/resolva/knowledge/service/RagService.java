package com.resolva.knowledge.service;

import com.resolva.knowledge.dto.response.SourceReference;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class RagService {

    private final VectorStore vectorStore;
    private final int topK;
    private final double similarityThreshold;

    public RagService(
            VectorStore vectorStore,
            @Value("${app.rag.top-k:5}") int topK,
            @Value("${app.rag.similarity-threshold:0.35}") double similarityThreshold) {
        this.vectorStore = vectorStore;
        this.topK = topK;
        this.similarityThreshold = similarityThreshold;
    }

    public RetrievalResult retrieve(String query, String userRole) {
        try {
            SearchRequest.Builder builder = SearchRequest.builder()
                    .query(query)
                    .topK(topK)
                    .similarityThreshold(similarityThreshold);

            if ("CUSTOMER".equals(userRole)) {
                builder.filterExpression(new FilterExpressionBuilder().eq("accessScope", "PUBLIC").build());
            }

            List<Document> matches = vectorStore.similaritySearch(builder.build());
            if (matches == null || matches.isEmpty()) {
                return new RetrievalResult("", List.of(), false);
            }

            StringBuilder context = new StringBuilder();
            Map<UUID, SourceReference> uniqueSources = new LinkedHashMap<>();

            for (Document doc : matches) {
                Map<String, Object> meta = doc.getMetadata();
                String filename = String.valueOf(meta.getOrDefault("filename", "knowledge-document"));
                String docIdRaw = String.valueOf(meta.getOrDefault("documentId", ""));
                try {
                    UUID docId = UUID.fromString(docIdRaw);
                    uniqueSources.putIfAbsent(docId, new SourceReference(docId, filename));
                } catch (IllegalArgumentException ignored) {
                    // Skip malformed metadata IDs without crashing retrieval
                }
                context.append("[Source: ").append(filename).append("]\n")
                        .append(doc.getText() != null ? doc.getText() : "")
                        .append("\n\n");
            }
            return new RetrievalResult(context.toString().trim(), List.copyOf(uniqueSources.values()), true);
        } catch (Exception ex) {
            log.warn("Vector similarity search unavailable: {}", ex.getMessage());
            return new RetrievalResult("", List.of(), false);
        }
    }

    public record RetrievalResult(
            String contextText,
            List<SourceReference> sources,
            boolean hasMatches
    ) {
    }
}
