package com.mediexplain.backend.entity;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "deletion_objects")
@IdClass(DeletionObject.DeletionObjectId.class)
@Getter
@Setter
@NoArgsConstructor
public class DeletionObject {

    @Id
    @Column(name = "deletion_request_id", nullable = false, updatable = false)
    private UUID deletionRequestId;

    @Id
    @Column(name = "storage_key", nullable = false, updatable = false, columnDefinition = "text")
    private String storageKey;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class DeletionObjectId implements Serializable {
        private static final long serialVersionUID = 1L;

        private UUID deletionRequestId;
        private String storageKey;
    }
}
