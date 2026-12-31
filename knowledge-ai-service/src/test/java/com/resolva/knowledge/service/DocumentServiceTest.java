package com.resolva.knowledge.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.resolva.knowledge.dto.response.DocumentResponse;
import com.resolva.knowledge.entity.AccessScope;
import com.resolva.knowledge.entity.DocumentStatus;
import com.resolva.knowledge.entity.KnowledgeDocument;
import com.resolva.knowledge.exception.InvalidDocumentException;
import com.resolva.knowledge.mapper.KnowledgeMapper;
import com.resolva.knowledge.repository.KnowledgeDocumentRepository;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {

    @TempDir
    Path tempDir;

    @Mock
    private KnowledgeDocumentRepository documentRepository;

    @Mock
    private VectorStore vectorStore;

    private DocumentService documentService;

    @BeforeEach
    void setUp() {
        documentService = new DocumentService(
                documentRepository,
                new DocumentExtractor(),
                new DocumentChunker(100, 20),
                vectorStore,
                new KnowledgeMapper(),
                tempDir.toString(),
                10
        );
    }

    @Test
    void uploadAndProcessTxtDocumentMarksProcessedAndStoresVectors() {
        byte[] content = "Refunds are eligible within 30 calendar days of delivery.".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "refund-policy.txt", "text/plain", content);
        when(documentRepository.save(any(KnowledgeDocument.class))).thenAnswer(inv -> inv.getArgument(0));

        DocumentResponse response = documentService.uploadAndProcess(
                file, "REFUND", AccessScope.PUBLIC, UUID.randomUUID());

        assertThat(response.status()).isEqualTo(DocumentStatus.PROCESSED);
        assertThat(response.chunkCount()).isEqualTo(1);
        assertThat(response.filename()).isEqualTo("refund-policy.txt");
        assertThat(response.accessScope()).isEqualTo(AccessScope.PUBLIC);
        verify(vectorStore).add(anyList());
    }

    @Test
    void uploadRejectsUnsupportedFileExtension() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "malware.exe", "application/octet-stream", "binary".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> documentService.uploadAndProcess(file, "GENERAL", AccessScope.PUBLIC, UUID.randomUUID()))
                .isInstanceOf(InvalidDocumentException.class)
                .hasMessageContaining("PDF and TXT");
    }

    @Test
    void deleteDocumentRemovesVectorsAndRepositoryRecord() {
        UUID docId = UUID.randomUUID();
        KnowledgeDocument doc = KnowledgeDocument.builder()
                .id(docId)
                .filename("old.txt")
                .fileType("TXT")
                .category("GENERAL")
                .accessScope(AccessScope.PUBLIC)
                .storagePath(tempDir.resolve(docId + ".txt").toString())
                .uploadedBy(UUID.randomUUID())
                .status(DocumentStatus.PROCESSED)
                .chunkCount(2)
                .build();
        when(documentRepository.findById(docId)).thenReturn(Optional.of(doc));

        documentService.deleteDocument(docId);

        verify(vectorStore).delete(any(Filter.Expression.class));
        verify(documentRepository).delete(doc);
    }
}
