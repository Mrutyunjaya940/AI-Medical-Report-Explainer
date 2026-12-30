package com.mediexplain.backend.entity;

import com.mediexplain.backend.enums.DeletionScope;
import com.mediexplain.backend.enums.DeletionStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "deletion_requests")
@Getter
@Setter
@NoArgsConstructor
public class DeletionRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "requester_reference", nullable = false)
    private UUID requesterReference;

    @Enumerated(EnumType.STRING)
    @Column(name = "scope", nullable = false, columnDefinition = "text")
    private DeletionScope scope;

    @Column(name = "target_reference", nullable = false)
    private UUID targetReference;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, columnDefinition = "text")
    private DeletionStatus status = DeletionStatus.PENDING;

    @CreationTimestamp
    @Column(name = "requested_at", nullable = false, updatable = false)
    private Instant requestedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "attempts", nullable = false)
    private Integer attempts = 0;

    @Column(name = "last_error_code", columnDefinition = "text")
    private String lastErrorCode;
}
