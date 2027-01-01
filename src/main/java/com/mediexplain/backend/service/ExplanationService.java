package com.mediexplain.backend.service;

import com.mediexplain.backend.dto.*;
import com.mediexplain.backend.entity.*;
import com.mediexplain.backend.enums.*;
import com.mediexplain.backend.exception.*;
import com.mediexplain.backend.mapper.*;
import com.mediexplain.backend.repository.*;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
public class ExplanationService {
    private final ReportService reports;
    private final AccountService accounts;
    private final ExplanationRepository explanations;
    private final ExplanationSourceRepository sources;
    private final KnowledgePassageRepository passages;
    private final KnowledgeDocumentRepository documents;
    private final ReportRevisionRepository revisions;
    private final ProcessingJobRepository jobs;
    private final JobMapper jobMapper;
    private final ExplanationMapper mapper;

    @Value("${mediexplain.model:}")
    private String model;
    @Value("${mediexplain.model-digest:}")
    private String digest;

    public ExplanationJobResponse queue(UUID id, ExplanationRequest request) {
        var report = reports.owned(id);
        accounts.requireConsent(report.getOwnerId());
        var language = Language.fromCode(request.language());
        var last = explanations.findFirstByReportIdAndRevisionNumberAndLanguageOrderByCreatedAtDescIdDesc(
                id,request.revisionNumber(),language);
        if (last.isPresent() && report.getCurrentRevision().equals(request.revisionNumber())
                && EnumSet.of(ExplanationStatus.PENDING,ExplanationStatus.GENERATING,ExplanationStatus.VALIDATED)
                .contains(last.get().getStatus())) {
            var job = jobs.findByDeduplicationKey("EXPLAIN:"+id+":"+request.revisionNumber()+":"+last.get().getId());
            if (job.isPresent()) return jobMapper.toExplanationResponse(job.get(),last.get());
        }
        reports.checkVersion(report,request.revisionNumber(),request.lockVersion());
        if ((report.getStatus()!=ReportStatus.CONFIRMED && report.getStatus()!=ReportStatus.READY)
                || revisions.findByReportIdAndRevisionNumberAndConfirmedAtIsNotNull(id,request.revisionNumber()).isEmpty())
            throw new RevisionConflictException();
        if (model.isBlank() || digest.isBlank()) throw new AiGenerationException();
        var result = new Explanation();
        result.setReportId(id);
        result.setRevisionNumber(request.revisionNumber());
        result.setModelIdentifier(model);
        result.setModelDigest(digest);
        result.setPromptVersion("passage-selection-v1");
        result.setLanguage(language);
        explanations.saveAndFlush(result);
        report.setStatus(ReportStatus.EXPLAINING);
        reports.record(report,"EXPLAIN");
        return jobMapper.toExplanationResponse(reports.enqueue(report, JobType.EXPLAIN,result.getId()),result);
    }

    public ExplanationResponse latest(UUID id, String code) {
        var report = reports.owned(id);
        var language = Language.fromCode(code);
        var result = explanations.findCurrentValidated(report.getOwnerId(),id,language,PageRequest.of(0,1))
                .stream().findFirst().orElseThrow(ResourceNotFoundException::new);
        return response(report,result);
    }

    public ExplanationResponse status(UUID id, UUID explanationId) {
        var report = reports.owned(id);
        return response(report,explanations.findById(explanationId)
                .filter(e -> id.equals(e.getReportId()) && report.getCurrentRevision().equals(e.getRevisionNumber()))
                .orElseThrow(ResourceNotFoundException::new));
    }

    public ExplanationResponse response(Report report, Explanation result) {
        var links = sources.findByExplanationIdOrderByCitationKeyAsc(result.getId());
        var text = passages.findAllById(links.stream().map(ExplanationSource::getPassageId).toList())
                .stream().collect(Collectors.toMap(KnowledgePassage::getId,Function.identity()));
        var docs = documents.findAllById(text.values().stream().map(KnowledgePassage::getDocumentId).toList())
                .stream().collect(Collectors.toMap(KnowledgeDocument::getId,Function.identity()));
        var failed = result.getStatus()==ExplanationStatus.FAILED || result.getStatus()==ExplanationStatus.REJECTED;
        return mapper.toResponse(report,result.getLanguage(),result,links,text,docs,failed ? "EXPLANATION_UNAVAILABLE" : null);
    }

    public ExportStatusResponse export(UUID id, ExportRequest request) {
        var report = reports.owned(id);
        accounts.requireConsent(report.getOwnerId());
        if (!report.getCurrentRevision().equals(request.revisionNumber())) throw new RevisionConflictException();
        explanations.findById(request.explanationId()).filter(e -> e.getReportId().equals(id)
                && request.revisionNumber().equals(e.getRevisionNumber()) && e.getStatus()==ExplanationStatus.VALIDATED)
                .orElseThrow(ResourceNotFoundException::new);
        var key = "EXPORT:"+id+":"+request.revisionNumber()+":"+request.explanationId();
        return jobMapper.toExportResponse(jobs.findByDeduplicationKey(key)
                .orElseGet(() -> reports.enqueue(report,JobType.EXPORT,request.explanationId())));
    }
}
