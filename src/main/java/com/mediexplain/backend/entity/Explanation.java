package com.mediexplain.backend.entity;

import com.mediexplain.backend.enums.ExplanationStatus;
import com.mediexplain.backend.enums.Language;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "explanations")
@Getter
@Setter
@NoArgsConstructor
public class Explanation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "report_id", nullable = false)
    private UUID reportId;

    @Column(name = "revision_number", nullable = false)
    private Integer revisionNumber;

    @Column(name = "language", nullable = false, length = 16)
    private Language language;

    @Column(name = "model_identifier", nullable = false, columnDefinition = "text")
    private String modelIdentifier;

    @Column(name = "model_digest", nullable = false, columnDefinition = "text")
    private String modelDigest;

    @Column(name = "prompt_version", nullable = false, columnDefinition = "text")
    private String promptVersion;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "generation_config", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> generationConfig = new HashMap<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, columnDefinition = "text")
    private ExplanationStatus status = ExplanationStatus.PENDING;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "structured_output", columnDefinition = "jsonb")
    private Map<String, Object> structuredOutput;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "validation_results", columnDefinition = "jsonb")
    private Map<String, Object> validationResults;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "input_sha256", length = 64)
    private String inputSha256;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;
}
