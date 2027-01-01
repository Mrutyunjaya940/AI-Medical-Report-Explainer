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
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.io.IOException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Transactional
public class ReportService {
    private final AccountService accounts;
    private final EntityManager em;
    private final ReportRepository reports;
    private final ReportFileRepository files;
    private final ReportMapper mapper;
    private final PaginationMapper pagination;
    private final DocumentExtractor extractor;
    private final FileStore storage;
    private final IdempotencyRequestRepository keys;
    private final ProcessingJobRepository jobs;
    private final FeedbackRepository feedback;
    private final FeedbackMapper feedbackMapper;
    private final ExplanationRepository explanations;
    private final AuditEventRepository audit;

    public Report owned(UUID id) {
        var report = reports.findByIdAndOwnerId(id, accounts.owner()).orElseThrow(ReportNotFoundException::new);
        em.refresh(report, LockModeType.PESSIMISTIC_WRITE);
        if (report.getStatus() == ReportStatus.DELETING) throw new ReportNotFoundException();
        return report;
    }

    public void checkVersion(Report report, int revision, long version) {
        if (report.getCurrentRevision() != revision || report.getLockVersion() != version)
            throw new RevisionConflictException();
    }

    public void record(Report report, String action) {
        var event = new AuditEvent();
        event.setActorReference(report.getOwnerId());
        event.setAction(action);
        event.setResourceType("REPORT");
        event.setResourceReference(report.getId());
        event.setOutcome("SUCCESS");
        audit.save(event);
    }

    public ProcessingJob enqueue(Report report, JobType type, UUID explanation) {
        var job = new ProcessingJob();
        job.setReportId(report.getId());
        job.setJobType(type);
        job.setRevisionNumber(report.getCurrentRevision());
        job.setExplanationId(explanation);
        job.setDeduplicationKey(type + ":" + report.getId() + ":" + report.getCurrentRevision() + ":" + explanation);
        return jobs.save(job);
    }

    public ReportUploadResponse upload(MultipartFile file, String key) {
        var owner = accounts.owner();
        accounts.requireConsent(owner);
        if (file.getSize() > 10485760) throw new FileTooLargeException();
        byte[] data;
        try { data = file.getBytes(); }
        catch (IOException e) { throw new InvalidFileException(e); }
        var hash = FileStore.digest(data);
        if (key != null) {
            var prior = keys.findById(new IdempotencyRequest.IdempotencyId(owner, key, "UPLOAD"));
            if (prior.isPresent() && prior.get().getExpiresAt().isAfter(Instant.now())) {
                if (!hash.equals(prior.get().getRequestSha256())) throw new RevisionConflictException();
                return mapper.toUploadResponse(owned(prior.get().getResourceReference()));
            }
        }
        var mime = extractor.validate(data);
        var report = new Report();
        report.setOwnerId(owner);
        reports.saveAndFlush(report);
        var rev = new ReportRevision();
        rev.setReportId(report.getId());
        rev.setRevisionNumber(1);
        em.persist(rev);
        var original = new ReportFile();
        original.setReportId(report.getId());
        original.setKind(FileKind.ORIGINAL);
        original.setMimeType(mime);
        storage.save(original, data);
        enqueue(report, JobType.EXTRACT, null);
        if (key != null) {
            var request = new IdempotencyRequest();
            request.setUserId(owner);
            request.setOperation("UPLOAD");
            request.setRequestKey(key);
            request.setRequestSha256(hash);
            request.setResponseCode(202);
            request.setResourceReference(report.getId());
            request.setExpiresAt(Instant.now().plusSeconds(86400));
            keys.save(request);
        }
        record(report, "UPLOAD");
        return mapper.toUploadResponse(report);
    }

    public PaginatedResponse<ReportResponse> history(int page, int size) {
        var pageable = PageRequest.of(page, size, Sort.by("createdAt","id").descending());
        return pagination.toResponse(reports.findByOwnerIdAndStatusNot(accounts.owner(), ReportStatus.DELETING, pageable),
                mapper::toResponse);
    }

    public ReportResponse get(UUID id) {
        var report = owned(id);
        String error = null;
        if (report.getStatus() == ReportStatus.FAILED) {
            error = jobs.findByDeduplicationKey("EXTRACT:" + id + ":" + report.getCurrentRevision() + ":null")
                    .map(ProcessingJob::getLastErrorCode).orElse("EXTRACTION_FAILED");
        }
        return mapper.toResponse(report, error);
    }

    public record Download(String mime, byte[] bytes) {}

    public Download download(UUID id, FileKind kind, UUID explanationId) {
        var report = owned(id);
        var file = (explanationId == null ? files.findFirstByReportIdAndKindOrderByCreatedAtDesc(id,kind)
                : files.findFirstByReportIdAndExplanationIdAndKindOrderByCreatedAtDesc(id, explanationId,kind))
                .orElseThrow(ResourceNotFoundException::new);
        if (kind == FileKind.SUMMARY && !report.getCurrentRevision().equals(file.getRevisionNumber()))
            throw new ResourceNotFoundException();
        record(report, "READ_" + kind);
        return new Download(file.getMimeType(), storage.read(file));
    }

    public FeedbackResponse feedback(UUID id, FeedbackRequest request) {
        var report = owned(id);
        if (request.explanationId() != null)
            explanations.findById(request.explanationId()).filter(e -> id.equals(e.getReportId()))
                    .orElseThrow(ResourceNotFoundException::new);
        return feedbackMapper.toResponse(feedback.saveAndFlush(feedbackMapper.toEntity(report.getOwnerId(),id,request)));
    }
}
