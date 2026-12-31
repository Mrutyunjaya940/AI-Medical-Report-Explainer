package com.mediexplain.backend.mapper;

import com.mediexplain.backend.dto.UserPreferenceRequest;
import com.mediexplain.backend.entity.*;
import com.mediexplain.backend.enums.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import static org.junit.jupiter.api.Assertions.*;

class MapperTest {
    @Test
    void preferencesAndPaginationRoundTrip() {
        var mapper = new UserMapper();
        var user = new AppUser();
        for (String code : List.of("en", "hi", "or")) {
            mapper.applyPreferences(user, new UserPreferenceRequest(code));
            assertEquals(code, mapper.toResponse(user).preferredLanguage());
        }
        var page = new PageImpl<>(List.of(user), PageRequest.of(1, 1), 6);
        var result = new PaginationMapper().toResponse(page, mapper::toResponse);
        assertEquals(6, result.totalElements());
        assertEquals(1, result.page());
        assertEquals("or", result.items().getFirst().preferredLanguage());
    }

    @Test
    void preservesDecimalScaleAndOmitsBrokenCoordinates() {
        var row = new Observation();
        row.setRawValue("<5.00");
        row.setNumericValue(new BigDecimal("5.00"));
        row.setRangeLow(new BigDecimal("1E-8"));
        row.setSourceBbox(Map.of("x", 12));
        row.setWarnings(List.of(Map.of("message", "Check value", "internal", "private")));
        var result = new ObservationMapper().toResponse(row);
        assertEquals("<5.00", result.rawValue());
        assertEquals("5.00", result.numericValue());
        assertEquals("0.00000001", result.rangeLow());
        assertNull(result.sourceBox());
        assertEquals(List.of("Check value"), result.warnings());
    }

    @Test
    void rejectsMixedReportData() {
        var report = new Report();
        report.setId(UUID.randomUUID());
        var row = new Observation();
        row.setReportId(UUID.randomUUID());
        assertThrows(IllegalArgumentException.class, () ->
                new ObservationMapper().toListResponse(report, List.of(), List.of(row)));
    }

    @Test
    void hidesRejectedContentAndRejectsStaleRevisions() {
        var report = new Report();
        report.setId(UUID.randomUUID());
        var explanation = new Explanation();
        explanation.setReportId(report.getId());
        explanation.setRevisionNumber(1);
        explanation.setLanguage(Language.HINDI);
        explanation.setStatus(ExplanationStatus.REJECTED);
        explanation.setStructuredOutput(Map.of("overview", "hidden"));
        var mapper = new ExplanationMapper();
        assertNull(mapper.toResponse(report, Language.HINDI, explanation,
                List.of(), Map.of(), Map.of(), null).content());
        report.setCurrentRevision(2);
        assertThrows(IllegalArgumentException.class, () -> mapper.toResponse(report, Language.HINDI,
                explanation, List.of(), Map.of(), Map.of(), null));
    }

    @Test
    void resolvesOnlyStoredCitations() {
        var report = new Report();
        report.setId(UUID.randomUUID());
        var e = new Explanation();
        e.setId(UUID.randomUUID());
        e.setReportId(report.getId());
        e.setRevisionNumber(1);
        e.setLanguage(Language.ENGLISH);
        e.setStatus(ExplanationStatus.VALIDATED);
        e.setStructuredOutput(Map.of("overview", "Summary", "doctorQuestions", List.of(),
                "limitations", List.of(), "sources", List.of("untrusted"),
                "testExplanations", List.of(Map.of("observationId", UUID.randomUUID().toString(),
                        "explanation", "Demo", "citationKeys", List.of("A")))));
        var doc = new KnowledgeDocument();
        doc.setId(UUID.randomUUID());
        doc.setTitle("Stored source");
        var passage = new KnowledgePassage();
        passage.setId(UUID.randomUUID());
        passage.setDocumentId(doc.getId());
        var link = new ExplanationSource();
        link.setExplanationId(e.getId());
        link.setPassageId(passage.getId());
        link.setCitationKey("A");
        var mapper = new ExplanationMapper();
        assertThrows(IllegalStateException.class, () -> mapper.toResponse(report, Language.ENGLISH,
                e, List.of(), Map.of(), Map.of(), null));
        var response = mapper.toResponse(report, Language.ENGLISH, e, List.of(link),
                Map.of(passage.getId(), passage), Map.of(doc.getId(), doc), null);
        assertEquals("Stored source", response.content().sources().getFirst().title());
    }
}
