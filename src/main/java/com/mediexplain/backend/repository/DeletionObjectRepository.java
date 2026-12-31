package com.mediexplain.backend.repository;

import com.mediexplain.backend.entity.DeletionObject;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeletionObjectRepository extends JpaRepository<DeletionObject, DeletionObject.DeletionObjectId> {

    List<DeletionObject> findByDeletionRequestIdAndDeletedAtIsNull(UUID deletionRequestId);
}
