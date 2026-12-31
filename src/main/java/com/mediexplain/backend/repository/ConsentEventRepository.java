package com.mediexplain.backend.repository;

import com.mediexplain.backend.entity.ConsentEvent;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConsentEventRepository extends JpaRepository<ConsentEvent, UUID> {

    List<ConsentEvent> findByUserIdAndPurposeOrderByOccurredAtDesc(UUID userId, String purpose, Pageable page);
}
