package com.mediexplain.backend.repository;

import com.mediexplain.backend.entity.ReportRevision;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportRevisionRepository extends JpaRepository<ReportRevision, ReportRevision.RevisionId> {

    Optional<ReportRevision> findByReportIdAndRevisionNumberAndConfirmedAtIsNotNull(
            UUID reportId, int revisionNumber);
}
