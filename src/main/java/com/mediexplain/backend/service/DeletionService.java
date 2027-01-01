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
import org.springframework.data.domain.Pageable;

@Service
@RequiredArgsConstructor
@Transactional
public class DeletionService {
    private final AccountService accounts;
    private final ReportService access;
    private final ReportRepository reports;
    private final ReportFileRepository files;
    private final DeletionRequestRepository requests;
    private final DeletionObjectRepository objects;
    private final DeletionMapper mapper;
    private final EntityManager em;
    private final FileStore storage;

    public DeletionRequestResponse status(UUID id) {
        return mapper.toResponse(requests.findByIdAndRequesterReference(id,accounts.current(true).getId())
                .orElseThrow(ResourceNotFoundException::new));
    }

    public DeletionRequestResponse start(UUID reportId) {
        var user = accounts.current(false);
        var request = new DeletionRequest();
        request.setRequesterReference(user.getId());
        request.setScope(reportId == null ? DeletionScope.ACCOUNT : DeletionScope.REPORT);
        request.setTargetReference(reportId == null ? user.getId() : reportId);
        requests.saveAndFlush(request);
        if (reportId == null) {
            user.setStatus(UserStatus.DELETION_PENDING);
            for (var report : reports.findByOwnerId(user.getId(),Pageable.unpaged())) mark(report,request);
        } else mark(access.owned(reportId),request);
        return mapper.toResponse(request);
    }

    private void mark(Report report, DeletionRequest request) {
        em.refresh(report,LockModeType.PESSIMISTIC_WRITE);
        report.setStatus(ReportStatus.DELETING);
        em.createNativeQuery("""
                update processing_jobs set status='CANCELLED',completed_at=now(),locked_by=null,lease_expires_at=null
                where report_id=?1 and status in ('QUEUED','RUNNING')
                """).setParameter(1,report.getId()).executeUpdate();
        for (var file : files.findAllByReportId(report.getId())) {
            var object = new DeletionObject();
            object.setDeletionRequestId(request.getId());
            object.setStorageKey(file.getStorageKey());
            em.persist(object);
        }
        access.record(report,"DELETE_REQUEST");
    }

    public void processNext() {
        var pending = em.createNativeQuery("""
                select * from deletion_requests where status='PENDING'
                order by requested_at limit 1 for update skip locked
                """,DeletionRequest.class).getResultList();
        if (!pending.isEmpty()) process((DeletionRequest) pending.getFirst());
    }

    public void process(DeletionRequest request) {
        request.setAttempts(request.getAttempts()+1);
        for (var object : objects.findByDeletionRequestIdAndDeletedAtIsNull(request.getId())) {
            try {
                storage.delete(object.getStorageKey());
                object.setDeletedAt(Instant.now());
            } catch (StorageUnavailableException ex) {
                request.setLastErrorCode("STORAGE_UNAVAILABLE");
                if (request.getAttempts() >= 5) request.setStatus(DeletionStatus.FAILED);
                return;
            }
        }
        var owner = request.getRequesterReference();
        // The reviewer and feedback ownership FKs are immediate. Remove these rows
        // before the parent report, independent of cascade trigger ordering.
        String targets = "select id from reports where owner_id=?1 and status='DELETING'"
                + (request.getScope()==DeletionScope.REPORT ? " and id=?2" : "");
        for (String table : java.util.List.of("feedback","observations","processing_jobs","report_files","report_revisions")) {
            var query = em.createNativeQuery("delete from " + table + " where report_id in (" + targets + ")")
                    .setParameter(1,owner);
            if (request.getScope()==DeletionScope.REPORT) query.setParameter(2,request.getTargetReference());
            query.executeUpdate();
        }
        if (request.getScope()==DeletionScope.REPORT) {
            em.createNativeQuery("delete from idempotency_requests where user_id=?1 and resource_reference=?2")
                    .setParameter(1,owner).setParameter(2,request.getTargetReference()).executeUpdate();
            em.createNativeQuery("delete from reports where id=?1 and owner_id=?2 and status='DELETING'")
                    .setParameter(1,request.getTargetReference()).setParameter(2,owner).executeUpdate();
        } else {
            em.createNativeQuery("delete from reports where owner_id=?1 and status='DELETING'").setParameter(1,owner).executeUpdate();
            em.createNativeQuery("delete from consent_events where user_id=?1").setParameter(1,owner).executeUpdate();
            em.createNativeQuery("delete from idempotency_requests where user_id=?1").setParameter(1,owner).executeUpdate();
            em.createNativeQuery("delete from app_users where id=?1 and status='DELETION_PENDING'").setParameter(1,owner).executeUpdate();
        }
        request.setLastErrorCode(null);
        request.setStatus(DeletionStatus.COMPLETED);
        request.setCompletedAt(Instant.now());
    }
}
