package com.resolva.knowledge.repository;

import com.resolva.knowledge.entity.AccessScope;
import com.resolva.knowledge.entity.KnowledgeDocument;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KnowledgeDocumentRepository extends JpaRepository<KnowledgeDocument, UUID> {

    List<KnowledgeDocument> findAllByOrderByCreatedAtDesc();

    List<KnowledgeDocument> findByAccessScopeOrderByCreatedAtDesc(AccessScope accessScope);
}
