package com.resolva.knowledge.service;

import com.resolva.knowledge.exception.InvalidDocumentException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.core.io.PathResource;
import org.springframework.stereotype.Component;

@Component
public class DocumentExtractor {

    public String extractText(Path filePath, String fileType) {
        if (!Files.exists(filePath)) {
            throw new InvalidDocumentException("Stored document file could not be found");
        }
        String rawText = switch (fileType.toLowerCase()) {
            case "txt" -> readTextFile(filePath);
            case "pdf" -> readPdfFile(filePath);
            default -> throw new InvalidDocumentException("Unsupported file type: " + fileType);
        };
        return cleanText(rawText);
    }

    private String readTextFile(Path filePath) {
        try {
            return Files.readString(filePath, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new InvalidDocumentException("Failed to read TXT document: " + ex.getMessage());
        }
    }

    private String readPdfFile(Path filePath) {
        try {
            PagePdfDocumentReader reader = new PagePdfDocumentReader(new PathResource(filePath));
            List<Document> pages = reader.get();
            if (pages == null || pages.isEmpty()) {
                return "";
            }
            return pages.stream()
                    .map(Document::getText)
                    .filter(text -> text != null && !text.isBlank())
                    .collect(Collectors.joining("\n\n"));
        } catch (Exception ex) {
            throw new InvalidDocumentException("Failed to extract text from PDF document: " + ex.getMessage());
        }
    }

    private String cleanText(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        return raw
                .replace("\u0000", "")
                .replaceAll("\r\n?", "\n")
                .replaceAll("[ \\t]+", " ")
                .replaceAll("\n{3,}", "\n\n")
                .trim();
    }
}
