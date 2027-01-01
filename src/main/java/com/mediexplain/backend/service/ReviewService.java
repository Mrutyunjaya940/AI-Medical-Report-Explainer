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

@Service
@RequiredArgsConstructor
@Transactional
public class ReviewService {
    private final ReportService reports;
    private final AccountService accounts;
    private final ObservationRepository observations;
    private final ReportPageRepository pages;
    private final ObservationMapper mapper;
    private final ReportMapper reportMapper;
    private final EntityManager em;
    private final CbcParser parser;

    public ObservationListResponse list(UUID id) {
        var report = reports.owned(id);
        return mapper.toListResponse(report, pages.findByReportIdOrderByPageNumberAsc(id),
                observations.findByReportIdAndRevisionNumber(id,report.getCurrentRevision()));
    }

    private Report editable(UUID id, int rev, long version) {
        var report = reports.owned(id);
        reports.checkVersion(report,rev,version);
        accounts.requireConsent(report.getOwnerId());
        if (report.getStatus() != ReportStatus.REVIEW_REQUIRED) throw new RevisionConflictException();
        return report;
    }

    public ObservationListResponse correct(UUID id, ObservationUpdateRequest request) {
        var report = editable(id,request.revisionNumber(),request.lockVersion());
        Set<UUID> seen = new HashSet<>();
        for (var edit : request.corrections()) {
            if (!seen.add(edit.observationId())) throw new RevisionConflictException();
            var o = observations.findByIdAndReportIdAndRevisionNumber(edit.observationId(),id,request.revisionNumber())
                    .orElseThrow(ResourceNotFoundException::new);
            o.setOriginalTestName(edit.originalTestName().strip());
            o.setRawValue(edit.rawValue().strip());
            o.setRawUnit(edit.rawUnit());
            o.setRawReferenceRange(edit.rawReferenceRange());
            o.setNormalizedUnit(null);
            o.setQualitativeValue(null);
            o.setLabFlag(null);
            o.setReferenceContext(null);
            parser.calculate(o);
            o.setRequiresReview(!edit.reviewed());
            o.setReviewedAt(edit.reviewed() ? Instant.now() : null);
            o.setReviewedBy(edit.reviewed() ? report.getOwnerId() : null);
        }
        report.setUpdatedAt(Instant.now());
        em.flush();
        reports.record(report,"CORRECT");
        return list(id);
    }

    public ReportResponse confirm(UUID id, ConfirmRevisionRequest request) {
        var report = editable(id,request.revisionNumber(),request.lockVersion());
        var rows = observations.findByReportIdAndRevisionNumber(id,request.revisionNumber());
        if (rows.isEmpty() || rows.stream().anyMatch(Observation::getRequiresReview))
            throw new RevisionConflictException();
        var rev = em.find(ReportRevision.class,new ReportRevision.RevisionId(id,request.revisionNumber()));
        if (rev.getConfirmedAt() != null) throw new RevisionConflictException();
        rev.setConfirmedAt(Instant.now());
        rev.setConfirmedBy(report.getOwnerId());
        report.setStatus(ReportStatus.CONFIRMED);
        reports.record(report,"CONFIRM");
        em.flush();
        return reportMapper.toResponse(report);
    }
}
