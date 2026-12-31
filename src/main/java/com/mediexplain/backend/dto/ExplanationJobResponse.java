package com.mediexplain.backend.dto;

import com.mediexplain.backend.enums.ExplanationStatus;
import java.util.UUID;

public record ExplanationJobResponse(
        UUID jobId,
        UUID explanationId,
        UUID reportId,
        int revisionNumber,
        String language,
        ExplanationStatus status
) {}
