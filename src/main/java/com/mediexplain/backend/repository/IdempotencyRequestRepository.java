package com.mediexplain.backend.repository;

import com.mediexplain.backend.entity.IdempotencyRequest;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IdempotencyRequestRepository extends JpaRepository<IdempotencyRequest, IdempotencyRequest.IdempotencyId> {

    boolean existsByUserIdAndOperationAndRequestKeyAndExpiresAtAfter(
            UUID userId, String operation, String requestKey, Instant now);
}
