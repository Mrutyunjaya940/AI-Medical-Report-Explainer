package com.mediexplain.backend.repository;

import com.mediexplain.backend.entity.ReportPage;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportPageRepository extends JpaRepository<ReportPage, UUID> {

    List<ReportPage> findByReportIdOrderByPageNumberAsc(UUID reportId);

    Optional<ReportPage> findByReportIdAndPageNumber(UUID reportId, int pageNumber);
}
