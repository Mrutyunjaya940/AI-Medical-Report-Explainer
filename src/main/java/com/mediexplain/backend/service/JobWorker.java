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
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class JobWorker {
    private final TransactionTemplate tx;
    private final EntityManager em;
    private final ProcessingJobRepository jobs;
    private final AccountService accounts;
    private final ReportFileRepository files;
    private final ObservationRepository observations;
    private final ReportRevisionRepository revisions;
    private final ExplanationRepository explanations;
    private final DocumentExtractor extractor;
    private final FileStore storage;
    private final CbcParser parser;
    private final PassageSelector selector;
    private final ResultWriter writer;

    record Lease(UUID job, UUID owner, UUID report, String token, JobType type, UUID explanation, int revision) {}
    record Output(List<DocumentExtractor.Page> pages, List<PassageSelector.Selection> selected) {}

    public void runNext() {
        var lease = tx.execute(status -> {
            var expired = em.createNativeQuery("""
                    select j.* from processing_jobs j join reports r on r.id=j.report_id where j.status='RUNNING' and j.lease_expires_at < now()
                    order by j.lease_expires_at limit 1 for update of r, j skip locked
                    """,ProcessingJob.class).getResultList();
            if (!expired.isEmpty()) {
                var stale = (ProcessingJob) expired.getFirst();
                if (stale.getAttempts()>=stale.getMaxAttempts()) {
                    var report = em.find(Report.class,stale.getReportId());
                    if (report.getStatus()!=ReportStatus.DELETING && report.getCurrentRevision().equals(stale.getRevisionNumber()))
                        fail(report,stale,"LEASE_EXPIRED",false);
                    return null;
                }
                return claim(stale);
            }
            return jobs.lockNextQueued().map(this::claim).orElse(null);
        });
        if (lease != null) run(lease);
    }

    Lease claim(ProcessingJob job) {
        var report = em.find(Report.class,job.getReportId());
        if (report.getStatus()==ReportStatus.DELETING || !report.getCurrentRevision().equals(job.getRevisionNumber())) {
            job.setStatus(JobStatus.CANCELLED);
            return null;
        }
        if (!accounts.allowed(report.getOwnerId()) ||
                em.find(AppUser.class,report.getOwnerId()).getStatus()!=UserStatus.ACTIVE) {
            fail(report,job,"CONSENT_OR_ACCOUNT_INACTIVE",false);
            return null;
        }
        job.setLockedBy(UUID.randomUUID().toString());
        job.setStatus(JobStatus.RUNNING);
        job.setAttempts(job.getAttempts()+1);
        job.setLeaseExpiresAt(Instant.now().plusSeconds(600));
        if (job.getJobType()==JobType.EXTRACT) report.setStatus(ReportStatus.EXTRACTING);
        if (job.getJobType()==JobType.EXPLAIN)
            em.find(Explanation.class,job.getExplanationId()).setStatus(ExplanationStatus.GENERATING);
        return new Lease(job.getId(),report.getOwnerId(),report.getId(),job.getLockedBy(),job.getJobType(),
                job.getExplanationId(),report.getCurrentRevision());
    }

    private List<Observation> rows(Lease lease) {
        return observations.findByReportIdAndRevisionNumber(lease.report(),lease.revision())
                .stream().sorted(Comparator.comparing(Observation::getId)).toList();
    }

    void run(Lease lease) {
        try {
            // Expensive I/O is outside both database transactions.
            var output = switch (lease.type()) {
                case EXTRACT -> {
                    var file = files.findFirstByReportIdAndKindOrderByCreatedAtDesc(lease.report(),FileKind.ORIGINAL)
                            .orElseThrow();
                    yield new Output(extractor.extract(storage.read(file),file.getMimeType()),List.of());
                }
                case EXPLAIN -> {
                    revisions.findByReportIdAndRevisionNumberAndConfirmedAtIsNotNull(lease.report(),lease.revision())
                            .orElseThrow();
                    yield new Output(List.of(),selector.select(explanations.findById(lease.explanation()).orElseThrow(),rows(lease)));
                }
                case EXPORT -> new Output(List.of(),List.of());
            };
            tx.executeWithoutResult(s -> finish(lease,output,null));
        } catch (Exception ex) {
            if (ex instanceof InterruptedException) Thread.currentThread().interrupt();
            tx.executeWithoutResult(s -> finish(lease,null,ex));
        }
    }

    void finish(Lease lease, Output output, Exception error) {
        var user = em.find(AppUser.class,lease.owner(),LockModeType.PESSIMISTIC_WRITE);
        var report = em.find(Report.class,lease.report(),LockModeType.PESSIMISTIC_WRITE);
        var job = em.find(ProcessingJob.class,lease.job(),LockModeType.PESSIMISTIC_WRITE);
        if (user==null || report==null || job==null || job.getStatus()!=JobStatus.RUNNING
                || !lease.token().equals(job.getLockedBy()) || !job.getLeaseExpiresAt().isAfter(Instant.now())
                || report.getStatus()==ReportStatus.DELETING || report.getCurrentRevision()!=lease.revision()) return;
        if (user.getStatus()!=UserStatus.ACTIVE || !accounts.allowed(user.getId())) {
            fail(report,job,"CONSENT_OR_ACCOUNT_INACTIVE",false);
            return;
        }
        if (error!=null) {
            fail(report,job,lease.type()+"_FAILED",!(error instanceof AiGenerationException || error instanceof InvalidFileException));
            return;
        }
        if (lease.type()==JobType.EXTRACT) {
            int count=0;
            int number=0;
            for (var extracted : output.pages()) {
                var page = new ReportPage();
                page.setReportId(report.getId());
                page.setPageNumber(++number);
                page.setExtractionMethod(extracted.method());
                page.setExtractorVersion("cbc-v1");
                page.setWarnings(List.of("Check every result against the original. Some rows may be missing."));
                em.persist(page);
                for (var observation : parser.parse(extracted.text())) {
                    observation.setReportId(lease.report());
                    observation.setRevisionNumber(lease.revision());
                    observation.setSourcePageId(page.getId());
                    em.persist(observation);
                    count++;
                }
            }
            if (count==0) {
                fail(report,job,"NO_SUPPORTED_ROWS",false);
                return;
            }
            report.setStatus(ReportStatus.REVIEW_REQUIRED);
        } else {
            var result = em.find(Explanation.class,lease.explanation());
            if (lease.type()==JobType.EXPLAIN) writer.publish(report,result,rows(lease),output.selected());
            else writer.export(report,result,rows(lease));
        }
        job.setStatus(JobStatus.SUCCEEDED);
        job.setLastErrorCode(null);
        job.setCompletedAt(Instant.now());
        job.setLockedBy(null);
        job.setLeaseExpiresAt(null);
    }

    private void fail(Report report, ProcessingJob job, String code, boolean retry) {
        job.setLastErrorCode(code);
        job.setLockedBy(null);
        job.setLeaseExpiresAt(null);
        if (retry && job.getAttempts()<job.getMaxAttempts()) {
            job.setStatus(JobStatus.QUEUED);
            job.setAvailableAt(Instant.now().plusSeconds(5L << job.getAttempts()));
            return;
        }
        job.setStatus(JobStatus.FAILED);
        job.setCompletedAt(Instant.now());
        if (job.getJobType()==JobType.EXTRACT) report.setStatus(ReportStatus.FAILED);
        if (job.getJobType()==JobType.EXPLAIN) {
            var result = em.find(Explanation.class,job.getExplanationId());
            result.setStatus(ExplanationStatus.FAILED);
            result.setCompletedAt(Instant.now());
            report.setStatus(ReportStatus.CONFIRMED);
        }
    }
}
