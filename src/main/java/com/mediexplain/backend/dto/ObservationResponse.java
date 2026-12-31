package com.mediexplain.backend.dto;

import com.mediexplain.backend.enums.ComparisonStatus;
import com.mediexplain.backend.enums.ValueQualifier;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ObservationResponse(
        UUID id,
        String originalTestName,
        String rawValue,
        String numericValue,
        ValueQualifier valueQualifier,
        String qualitativeValue,
        String rawUnit,
        String normalizedUnit,
        String rawReferenceRange,
        String rangeLow,
        String rangeHigh,
        Boolean lowInclusive,
        Boolean highInclusive,
        String referenceContext,
        String labFlag,
        ComparisonStatus comparisonStatus,
        UUID sourcePageId,
        SourceBoxResponse sourceBox,
        boolean requiresReview,
        Instant reviewedAt,
        List<String> warnings
) {
    public ObservationResponse {
        warnings = List.copyOf(warnings);
    }
}
