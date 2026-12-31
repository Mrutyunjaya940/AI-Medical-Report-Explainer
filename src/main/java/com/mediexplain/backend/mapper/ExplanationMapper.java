package com.mediexplain.backend.mapper;

import com.mediexplain.backend.dto.ExplanationContentResponse;
import com.mediexplain.backend.dto.ExplanationResponse;
import com.mediexplain.backend.dto.ExplanationSourceResponse;
import com.mediexplain.backend.dto.TestExplanationResponse;
import com.mediexplain.backend.entity.Explanation;
import com.mediexplain.backend.entity.ExplanationSource;
import com.mediexplain.backend.entity.KnowledgeDocument;
import com.mediexplain.backend.entity.KnowledgePassage;
import com.mediexplain.backend.entity.Report;
import com.mediexplain.backend.enums.ExplanationStatus;
import com.mediexplain.backend.enums.Language;
import com.mediexplain.backend.enums.ReportStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class ExplanationMapper {

    // The service supplies the authorized report, requested language and stored citation records.
    public ExplanationResponse toResponse(Report report, Language language, Explanation explanation,
            List<ExplanationSource> links, Map<UUID, KnowledgePassage> passages,
            Map<UUID, KnowledgeDocument> documents, String publicErrorCode) {
        if (!report.getId().equals(explanation.getReportId())
                || !report.getCurrentRevision().equals(explanation.getRevisionNumber())
                || report.getStatus() == ReportStatus.DELETING || language != explanation.getLanguage()) {
            throw new IllegalArgumentException("Explanation does not match current report and language");
        }
        ExplanationContentResponse content = null;
        if (explanation.getStatus() == ExplanationStatus.VALIDATED) {
            var sources = links.stream().map(link -> source(explanation, link, passages, documents)).toList();
            content = content(explanation.getStructuredOutput(), sources);
        }
        return new ExplanationResponse(explanation.getId(), explanation.getReportId(),
                explanation.getRevisionNumber(), language.getCode(), explanation.getStatus(), content,
                explanation.getCreatedAt(), explanation.getCompletedAt(), publicErrorCode);
    }

    private ExplanationSourceResponse source(Explanation explanation, ExplanationSource link,
            Map<UUID, KnowledgePassage> passages, Map<UUID, KnowledgeDocument> documents) {
        var passage = passages.get(link.getPassageId());
        if (!explanation.getId().equals(link.getExplanationId()) || passage == null
                || !link.getPassageId().equals(passage.getId())) {
            throw new IllegalStateException("Missing or mismatched citation");
        }
        var doc = documents.get(passage.getDocumentId());
        if (doc == null || !passage.getDocumentId().equals(doc.getId())) {
            throw new IllegalStateException("Missing citation document");
        }
        return new ExplanationSourceResponse(link.getCitationKey(), doc.getTitle(), doc.getPublisher(),
                doc.getSourceUrl(), doc.getVersion(), doc.getReviewedAt());
    }

    private ExplanationContentResponse content(Map<String, Object> data, List<ExplanationSourceResponse> sources) {
        if (data == null || !(data.get("overview") instanceof String overview)
                || !(data.get("testExplanations") instanceof List<?> tests)) {
            throw new IllegalStateException("Missing explanation fields");
        }
        var mapped = new ArrayList<TestExplanationResponse>();
        var knownKeys = sources.stream().map(ExplanationSourceResponse::citationKey).toList();
        for (Object item : tests) {
            if (!(item instanceof Map<?, ?> test) || !(test.get("explanation") instanceof String text)) {
                throw new IllegalStateException("Invalid test explanation");
            }
            var keys = strings(test.get("citationKeys"));
            if (!knownKeys.containsAll(keys)) throw new IllegalStateException("Unknown citation key");
            var id = UUID.fromString(String.valueOf(test.get("observationId")));
            mapped.add(new TestExplanationResponse(id, text, keys));
        }
        return new ExplanationContentResponse(overview, mapped, strings(data.get("doctorQuestions")),
                strings(data.get("limitations")), sources);
    }

    private List<String> strings(Object field) {
        if (!(field instanceof List<?> items) || items.stream().anyMatch(v -> !(v instanceof String))) {
            throw new IllegalStateException("Expected an array of strings");
        }
        return items.stream().map(String.class::cast).toList();
    }
}
