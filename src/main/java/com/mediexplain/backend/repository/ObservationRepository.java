package com.mediexplain.backend.repository;

import com.mediexplain.backend.entity.Observation;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ObservationRepository extends JpaRepository<Observation, UUID> {

    List<Observation> findByReportIdAndRevisionNumber(UUID reportId, int revisionNumber);

    Optional<Observation> findByIdAndReportIdAndRevisionNumber(UUID id, UUID reportId, int revisionNumber);

    boolean existsByReportIdAndRevisionNumberAndRequiresReviewTrue(UUID reportId, int revisionNumber);
}
