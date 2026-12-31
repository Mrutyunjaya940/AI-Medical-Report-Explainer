package com.mediexplain.backend.repository;

import com.mediexplain.backend.entity.ExplanationSource;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExplanationSourceRepository extends JpaRepository<ExplanationSource, ExplanationSource.ExplanationSourceId> {

    List<ExplanationSource> findByExplanationIdOrderByCitationKeyAsc(UUID explanationId);
}
