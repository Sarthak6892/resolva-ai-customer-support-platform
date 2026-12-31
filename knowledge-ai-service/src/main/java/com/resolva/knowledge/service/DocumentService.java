package com.resolva.knowledge.service;

import com.resolva.knowledge.dto.response.DocumentResponse;
import com.resolva.knowledge.entity.AccessScope;
import com.resolva.knowledge.entity.DocumentStatus;
import com.resolva.knowledge.entity.KnowledgeDocument;
import com.resolva.knowledge.exception.InvalidDocumentException;
import com.resolva.knowledge.exception.ResourceNotFoundException;
import com.resolva.knowledge.mapper.KnowledgeMapper;
import com.resolva.knowledge.repository.KnowledgeDocumentRepository;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
public class DocumentService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "txt");

    private final KnowledgeDocumentRepository documentRepository;
    private final DocumentExtractor documentExtractor;
    private final DocumentChunker documentChunker;
    private final VectorStore vectorStore;
    private final KnowledgeMapper knowledgeMapper;
    private final Path uploadDir;
    private final long maxFileSizeBytes;

    public DocumentService(
            KnowledgeDocumentRepository documentRepository,
            DocumentExtractor documentExtractor,
            DocumentChunker documentChunker,
            VectorStore vectorStore,
            KnowledgeMapper knowledgeMapper,
            @Value("${app.knowledge.upload-dir:./uploads}") String uploadDirPath,
            @Value("${app.knowledge.max-file-size-mb:10}") long maxFileSizeMb) {
        this.documentRepository = documentRepository;
        this.documentExtractor = documentExtractor;
        this.documentChunker = documentChunker;
        this.vectorStore = vectorStore;
        this.knowledgeMapper = knowledgeMapper;
        this.uploadDir = Path.of(uploadDirPath).toAbsolutePath().normalize();
        this.maxFileSizeBytes = maxFileSizeMb * 1024L * 1024L;
    }

    @Transactional
    public DocumentResponse uploadAndProcess(
            MultipartFile file,
            String category,
            AccessScope accessScope,
            UUID uploadedBy) {
        validateFile(file);

        String originalFilename = sanitizeFilename(file.getOriginalFilename());
        String extension = extractExtension(originalFilename);
        UUID documentId = UUID.randomUUID();
        Path targetPath = storeFile(file, documentId, extension);

        String safeCategory = (category == null || category.isBlank()) ? "GENERAL" : category.trim().toUpperCase(Locale.ROOT);
        AccessScope safeScope = accessScope != null ? accessScope : AccessScope.PUBLIC;

        KnowledgeDocument doc = KnowledgeDocument.builder()
                .id(documentId)
                .filename(originalFilename)
                .fileType(extension.toUpperCase(Locale.ROOT))
                .category(safeCategory)
                .accessScope(safeScope)
                .storagePath(targetPath.toString())
                .uploadedBy(uploadedBy)
                .status(DocumentStatus.UPLOADED)
                .chunkCount(0)
                .build();

        documentRepository.save(doc);
        return knowledgeMapper.toDocumentResponse(processDocument(doc));
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> listDocuments(String role) {
        List<KnowledgeDocument> docs = ("ADMIN".equals(role) || "SUPPORT_AGENT".equals(role))
                ? documentRepository.findAllByOrderByCreatedAtDesc()
                : documentRepository.findByAccessScopeOrderByCreatedAtDesc(AccessScope.PUBLIC);
        return docs.stream().map(knowledgeMapper::toDocumentResponse).toList();
    }

    @Transactional(readOnly = true)
    public DocumentResponse getDocument(UUID documentId, String role) {
        KnowledgeDocument doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        if ("CUSTOMER".equals(role) && doc.getAccessScope() == AccessScope.INTERNAL) {
            throw new ResourceNotFoundException("Document not found");
        }
        return knowledgeMapper.toDocumentResponse(doc);
    }

    @Transactional
    public DocumentResponse reprocessDocument(UUID documentId) {
        KnowledgeDocument doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        deleteVectors(doc.getId());
        return knowledgeMapper.toDocumentResponse(processDocument(doc));
    }

    @Transactional
    public void deleteDocument(UUID documentId) {
        KnowledgeDocument doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        deleteVectors(doc.getId());
        try {
            Files.deleteIfExists(Path.of(doc.getStoragePath()));
        } catch (IOException ex) {
            log.warn("Could not remove stored file for documentId={}: {}", documentId, ex.getMessage());
        }
        documentRepository.delete(doc);
    }

    private KnowledgeDocument processDocument(KnowledgeDocument doc) {
        doc.setStatus(DocumentStatus.PROCESSING);
        doc.setErrorMessage(null);
        documentRepository.save(doc);

        try {
            String text = documentExtractor.extractText(Path.of(doc.getStoragePath()), doc.getFileType());
            if (text.isBlank()) {
                throw new InvalidDocumentException("No extractable text found in document");
            }
            List<Document> chunks = documentChunker.chunk(
                    doc.getId(), doc.getFilename(), doc.getCategory(), doc.getAccessScope(), text);
            if (chunks.isEmpty()) {
                throw new InvalidDocumentException("Document produced zero searchable chunks");
            }
            vectorStore.add(chunks);
            doc.setChunkCount(chunks.size());
            doc.setStatus(DocumentStatus.PROCESSED);
            log.info("Processed documentId={} filename={} chunks={}", doc.getId(), doc.getFilename(), chunks.size());
        } catch (Exception ex) {
            doc.setStatus(DocumentStatus.FAILED);
            doc.setChunkCount(0);
            String err = ex.getMessage() != null ? ex.getMessage() : "Document processing failed";
            doc.setErrorMessage(err.length() > 1000 ? err.substring(0, 1000) : err);
            log.error("Failed to process documentId={}: {}", doc.getId(), err);
        }
        return documentRepository.save(doc);
    }

    private void deleteVectors(UUID documentId) {
        try {
            var filter = new FilterExpressionBuilder().eq("documentId", documentId.toString()).build();
            vectorStore.delete(filter);
        } catch (Exception ex) {
            log.warn("Failed to delete vectors for documentId={}: {}", documentId, ex.getMessage());
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidDocumentException("Uploaded file must not be empty");
        }
        if (file.getSize() > maxFileSizeBytes) {
            throw new InvalidDocumentException("File size exceeds maximum limit");
        }
        String ext = extractExtension(sanitizeFilename(file.getOriginalFilename()));
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new InvalidDocumentException("Only PDF and TXT files are supported");
        }
    }

    private String sanitizeFilename(String original) {
        if (original == null || original.isBlank()) {
            throw new InvalidDocumentException("Filename is missing");
        }
        String cleaned = Path.of(original).getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
        if (cleaned.isBlank()) {
            throw new InvalidDocumentException("Invalid filename");
        }
        return cleaned;
    }

    private String extractExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            throw new InvalidDocumentException("File must have a valid extension (.pdf or .txt)");
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private Path storeFile(MultipartFile file, UUID documentId, String extension) {
        try {
            Files.createDirectories(uploadDir);
            Path target = uploadDir.resolve(documentId + "." + extension).normalize();
            if (!target.startsWith(uploadDir)) {
                throw new InvalidDocumentException("Invalid storage path");
            }
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return target;
        } catch (IOException ex) {
            throw new InvalidDocumentException("Failed to store uploaded file: " + ex.getMessage());
        }
    }
}
