package com.mediexplain.backend.repository;

import com.mediexplain.backend.entity.KnowledgePassage;
import com.mediexplain.backend.enums.Language;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface KnowledgePassageRepository extends JpaRepository<KnowledgePassage, UUID> {

    @Query("""
            select p from KnowledgePassage p
            join KnowledgeDocument d on d.id = p.documentId
            join PassageTest t on t.passageId = p.id
            where t.testId = :testId and p.language = :language
              and d.status = com.mediexplain.backend.enums.KnowledgeDocumentStatus.APPROVED
            order by d.reviewedAt desc, d.id, p.passageNumber
            """)
    List<KnowledgePassage> findApprovedForTest(@Param("testId") UUID testId,
                                               @Param("language") Language language);
}
