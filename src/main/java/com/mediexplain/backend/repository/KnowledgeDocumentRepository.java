package com.mediexplain.backend.repository;

import com.mediexplain.backend.entity.KnowledgeDocument;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KnowledgeDocumentRepository extends JpaRepository<KnowledgeDocument, UUID> {

    Optional<KnowledgeDocument> findBySourceUrlAndVersion(String sourceUrl, String version);
}
