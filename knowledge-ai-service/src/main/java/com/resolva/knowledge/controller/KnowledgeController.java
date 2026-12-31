package com.resolva.knowledge.controller;

import com.resolva.knowledge.dto.response.DocumentResponse;
import com.resolva.knowledge.entity.AccessScope;
import com.resolva.knowledge.service.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/knowledge/documents")
@RequiredArgsConstructor
@Tag(name = "Knowledge Base", description = "Document upload, vector ingestion, and management endpoints")
public class KnowledgeController {

    private final DocumentService documentService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Upload and ingest a PDF or TXT document (ADMIN only)")
    public ResponseEntity<DocumentResponse> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "GENERAL") String category,
            @RequestParam(defaultValue = "PUBLIC") AccessScope accessScope,
            @AuthenticationPrincipal Jwt jwt) {
        DocumentResponse response = documentService.uploadAndProcess(
                file, category, accessScope, UUID.fromString(jwt.getSubject()));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(summary = "List uploaded knowledge documents")
    public List<DocumentResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return documentService.listDocuments(jwt.getClaimAsString("role"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get document details")
    public DocumentResponse getById(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return documentService.getDocument(id, jwt.getClaimAsString("role"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete document and its vector embeddings (ADMIN only)")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        documentService.deleteDocument(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/reprocess")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete existing vectors and reprocess document (ADMIN only)")
    public DocumentResponse reprocess(@PathVariable UUID id) {
        return documentService.reprocessDocument(id);
    }
}
