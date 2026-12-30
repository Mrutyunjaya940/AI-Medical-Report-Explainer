package com.mediexplain.backend.entity;

import com.mediexplain.backend.enums.ComparisonStatus;
import com.mediexplain.backend.enums.ValueQualifier;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "observations")
@Getter
@Setter
@NoArgsConstructor
public class Observation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "report_id", nullable = false)
    private UUID reportId;

    @Column(name = "revision_number", nullable = false)
    private Integer revisionNumber;

    @Column(name = "test_id")
    private UUID testId;

    @Column(name = "source_page_id")
    private UUID sourcePageId;

    @Column(name = "original_test_name", nullable = false, columnDefinition = "text")
    private String originalTestName;

    @Column(name = "raw_value", nullable = false, columnDefinition = "text")
    private String rawValue;

    @Column(name = "numeric_value", columnDefinition = "numeric")
    private BigDecimal numericValue;

    @Enumerated(EnumType.STRING)
    @Column(name = "value_qualifier", columnDefinition = "text")
    private ValueQualifier valueQualifier;

    @Column(name = "qualitative_value", columnDefinition = "text")
    private String qualitativeValue;

    @Column(name = "raw_unit", columnDefinition = "text")
    private String rawUnit;

    @Column(name = "normalized_unit", columnDefinition = "text")
    private String normalizedUnit;

    @Column(name = "raw_reference_range", columnDefinition = "text")
    private String rawReferenceRange;

    @Column(name = "range_low", columnDefinition = "numeric")
    private BigDecimal rangeLow;

    @Column(name = "range_high", columnDefinition = "numeric")
    private BigDecimal rangeHigh;

    @Column(name = "low_inclusive")
    private Boolean lowInclusive;

    @Column(name = "high_inclusive")
    private Boolean highInclusive;

    @Column(name = "reference_context", columnDefinition = "text")
    private String referenceContext;

    @Column(name = "lab_flag", columnDefinition = "text")
    private String labFlag;

    @Enumerated(EnumType.STRING)
    @Column(name = "comparison_status", nullable = false, columnDefinition = "text")
    private ComparisonStatus comparisonStatus = ComparisonStatus.UNDETERMINED;

    @Column(name = "source_excerpt", columnDefinition = "text")
    private String sourceExcerpt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "source_bbox", columnDefinition = "jsonb")
    private Map<String, Object> sourceBbox;

    @Column(name = "extraction_confidence", columnDefinition = "numeric")
    private BigDecimal extractionConfidence;

    @Column(name = "requires_review", nullable = false)
    private Boolean requiresReview = true;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "warnings", nullable = false, columnDefinition = "jsonb")
    private List<Object> warnings = new ArrayList<>();
}
