package com.mediexplain.backend.repository;

import com.mediexplain.backend.entity.DeletionRequest;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeletionRequestRepository extends JpaRepository<DeletionRequest, UUID> {

    Optional<DeletionRequest> findByIdAndRequesterReference(UUID id, UUID requesterReference);
}
