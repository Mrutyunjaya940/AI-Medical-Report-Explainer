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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "idempotency_requests")
@IdClass(IdempotencyRequest.IdempotencyId.class)
@Getter
@Setter
@NoArgsConstructor
public class IdempotencyRequest {

    @Id
    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Id
    @Column(name = "request_key", nullable = false, updatable = false, columnDefinition = "text")
    private String requestKey;

    @Id
    @Column(name = "operation", nullable = false, updatable = false, columnDefinition = "text")
    private String operation;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "request_sha256", nullable = false, length = 64)
    private String requestSha256;

    @Column(name = "resource_reference")
    private UUID resourceReference;

    @Column(name = "response_code")
    private Integer responseCode;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class IdempotencyId implements Serializable {
        private static final long serialVersionUID = 1L;

        private UUID userId;
        private String requestKey;
        private String operation;
    }
}
