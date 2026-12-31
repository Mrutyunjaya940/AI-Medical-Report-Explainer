package com.mediexplain.backend.repository;

import com.mediexplain.backend.entity.*;
import com.mediexplain.backend.enums.*;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class RepositoryIntegrationTest {
    @Autowired AppUserRepository users;
    @Autowired ReportRepository reports;
    @Autowired ReportRevisionRepository revisions;
    @Autowired ExplanationRepository explanations;
    @Autowired KnowledgePassageRepository passages;
    @Autowired EntityManager em;

    @Test
    void reportAccessAndExplanationDependOnOwnerLanguageAndCurrentRevision() {
        var user = new AppUser();
        user.setIdentityIssuer("https://example.invalid");
        user.setIdentitySubject(UUID.randomUUID().toString());
        UUID owner = users.save(user).getId();
        var report = new Report();
        report.setOwnerId(owner);
        report.setStatus(ReportStatus.READY);
        UUID id = reports.save(report).getId();
        var revision = new ReportRevision();
        revision.setReportId(id);
        revision.setRevisionNumber(1);
        revision.setConfirmedBy(owner);
        revision.setConfirmedAt(Instant.now());
        revisions.saveAndFlush(revision);
        var result = new Explanation();
        result.setReportId(id);
        result.setRevisionNumber(1);
        result.setLanguage(Language.ODIA);
        result.setModelIdentifier("test");
        result.setModelDigest("test");
        result.setPromptVersion("test");
        result.setStatus(ExplanationStatus.VALIDATED);
        result.setCompletedAt(Instant.now());
        result.setValidationResults(Map.of("test", true));
        result.setStructuredOutput(Map.of("overview", "Synthetic"));
        explanations.saveAndFlush(result);
        em.clear();
        var page = PageRequest.of(0, 1);
        UUID other = UUID.randomUUID();
        assertTrue(reports.findByIdAndOwnerId(id, other).isEmpty());
        assertTrue(revisions.findById(new ReportRevision.RevisionId(id, 1)).isPresent());
        assertEquals(result.getId(), explanations.findCurrentValidated(owner, id, Language.ODIA, page).getFirst().getId());
        assertTrue(explanations.findCurrentValidated(other, id, Language.ODIA, page).isEmpty());
        assertTrue(explanations.findCurrentValidated(owner, id, Language.HINDI, page).isEmpty());
        var next = new ReportRevision();
        next.setReportId(id);
        next.setRevisionNumber(2);
        revisions.save(next);
        reports.findByIdAndOwnerId(id, owner).orElseThrow().setCurrentRevision(2);
        em.flush();
        em.createNativeQuery("SET CONSTRAINTS ALL IMMEDIATE").executeUpdate();
        assertTrue(explanations.findCurrentValidated(owner, id, Language.ODIA, page).isEmpty());
    }

    @Test
    void retrievalExcludesDraftDocuments() {
        var test = new TestCatalogEntry();
        test.setCode(UUID.randomUUID().toString());
        test.setDisplayName("Synthetic");
        em.persist(test);
        var doc = new KnowledgeDocument();
        doc.setTitle("Synthetic");
        doc.setSourceUrl("https://example.invalid/" + test.getId());
        doc.setVersion("1");
        doc.setContentSha256("a".repeat(64));
        doc.setReusePermission("Test only");
        em.persist(doc);
        var passage = new KnowledgePassage();
        passage.setDocumentId(doc.getId());
        passage.setPassageNumber(1);
        passage.setContent("Synthetic");
        passage.setLanguage(Language.ENGLISH);
        em.persist(passage);
        var link = new PassageTest();
        link.setTestId(test.getId());
        link.setPassageId(passage.getId());
        em.persist(link);
        em.flush();
        assertTrue(passages.findApprovedForTest(test.getId(), Language.ENGLISH).isEmpty());
        doc.setReviewedAt(Instant.now());
        doc.setReviewedByReference("test");
        doc.setStatus(KnowledgeDocumentStatus.APPROVED);
        em.flush();
        assertEquals(1, passages.findApprovedForTest(test.getId(), Language.ENGLISH).size());
        assertTrue(passages.findApprovedForTest(test.getId(), Language.ODIA).isEmpty());
    }
}
