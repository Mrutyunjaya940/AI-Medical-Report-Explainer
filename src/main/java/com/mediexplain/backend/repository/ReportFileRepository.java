package com.mediexplain.backend.repository;

import com.mediexplain.backend.entity.ReportFile;
import com.mediexplain.backend.enums.FileKind;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportFileRepository extends JpaRepository<ReportFile, UUID> {

    Optional<ReportFile> findFirstByReportIdAndKindOrderByCreatedAtDesc(UUID reportId, FileKind kind);

    List<ReportFile> findAllByReportId(UUID reportId);

    Optional<ReportFile> findFirstByReportIdAndExplanationIdAndKindOrderByCreatedAtDesc(
            UUID reportId, UUID explanationId, FileKind kind);
}
