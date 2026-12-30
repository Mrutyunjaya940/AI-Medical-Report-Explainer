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
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "report_revisions")
@IdClass(ReportRevision.RevisionId.class)
@Getter
@Setter
@NoArgsConstructor
public class ReportRevision {

    @Id
    @Column(name = "report_id", nullable = false, updatable = false)
    private UUID reportId;

    @Id
    @Column(name = "revision_number", nullable = false, updatable = false)
    private Integer revisionNumber;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    @Column(name = "confirmed_by")
    private UUID confirmedBy;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class RevisionId implements Serializable {
        private static final long serialVersionUID = 1L;

        private UUID reportId;
        private Integer revisionNumber;
    }
}
