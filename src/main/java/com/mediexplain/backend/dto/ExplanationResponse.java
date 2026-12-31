package com.mediexplain.backend.dto;

import com.mediexplain.backend.enums.ExplanationStatus;
import java.time.Instant;
import java.util.UUID;

public record ExplanationResponse(
        UUID id,
        UUID reportId,
        int revisionNumber,
        String language,
        ExplanationStatus status,
        ExplanationContentResponse content,
        Instant createdAt,
        Instant completedAt,
        String errorCode
) {
    public ExplanationResponse {
        if ((status == ExplanationStatus.VALIDATED) != (content != null)) {
            throw new IllegalArgumentException("Only validated explanations must include content");
        }
    }
}
