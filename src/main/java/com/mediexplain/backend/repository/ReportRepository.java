package com.mediexplain.backend.repository;

import com.mediexplain.backend.entity.Report;
import com.mediexplain.backend.enums.ReportStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportRepository extends JpaRepository<Report, UUID> {

    Optional<Report> findByIdAndOwnerId(UUID id, UUID ownerId);

    Page<Report> findByOwnerIdAndStatusNot(UUID ownerId, ReportStatus status, Pageable page);
    Page<Report> findByOwnerId(UUID ownerId, Pageable page);

    Page<Report> findByOwnerIdAndStatus(UUID ownerId, ReportStatus status, Pageable page);

    long countByOwnerIdAndStatus(UUID ownerId, ReportStatus status);
}
