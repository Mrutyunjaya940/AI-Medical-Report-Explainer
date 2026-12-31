package com.mediexplain.backend.repository;

import com.mediexplain.backend.entity.AuditEvent;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditEventRepository extends JpaRepository<AuditEvent, UUID> {

    Page<AuditEvent> findByResourceTypeAndResourceReference(String type, UUID resourceId, Pageable page);
}
