package com.mediexplain.backend.repository;

import com.mediexplain.backend.entity.Explanation;
import com.mediexplain.backend.enums.Language;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExplanationRepository extends JpaRepository<Explanation, UUID> {

    Optional<Explanation> findFirstByReportIdAndRevisionNumberAndLanguageOrderByCreatedAtDescIdDesc(
            UUID reportId, int revisionNumber, Language language);

    @Query("""
            select e from Explanation e
            join Report r on r.id = e.reportId and r.currentRevision = e.revisionNumber
            join ReportRevision v on v.reportId = r.id and v.revisionNumber = r.currentRevision
            where r.ownerId = :ownerId and r.id = :reportId
              and r.status <> com.mediexplain.backend.enums.ReportStatus.DELETING
              and v.confirmedAt is not null and e.language = :language
              and e.status = com.mediexplain.backend.enums.ExplanationStatus.VALIDATED
            order by e.completedAt desc, e.id desc
            """)
    List<Explanation> findCurrentValidated(@Param("ownerId") UUID ownerId,
                                           @Param("reportId") UUID reportId,
                                           @Param("language") Language language, Pageable page);
}
