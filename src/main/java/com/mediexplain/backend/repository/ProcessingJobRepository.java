package com.mediexplain.backend.repository;

import com.mediexplain.backend.entity.ProcessingJob;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

public interface ProcessingJobRepository extends JpaRepository<ProcessingJob, UUID> {

    Optional<ProcessingJob> findByDeduplicationKey(String deduplicationKey);

    // The caller must set RUNNING, lease, worker and attempt count in the same transaction.
    @Query(value = """
            select j.* from processing_jobs j
            join reports r on r.id = j.report_id
            where r.status <> 'DELETING' and j.status = 'QUEUED'
              and j.available_at <= current_timestamp and j.attempts < j.max_attempts
              and (j.revision_number is null or j.revision_number = r.current_revision)
            order by j.available_at, j.created_at, j.id
            limit 1 for update of r, j skip locked
            """, nativeQuery = true)
    @Transactional(propagation = Propagation.MANDATORY)
    Optional<ProcessingJob> lockNextQueued();
}
