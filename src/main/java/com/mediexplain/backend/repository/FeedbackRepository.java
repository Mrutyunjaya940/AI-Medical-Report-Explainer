package com.mediexplain.backend.repository;

import com.mediexplain.backend.entity.Feedback;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeedbackRepository extends JpaRepository<Feedback, UUID> {

    Page<Feedback> findByUserIdAndReportId(UUID userId, UUID reportId, Pageable page);
}
