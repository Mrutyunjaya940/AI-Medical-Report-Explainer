package com.mediexplain.backend.dto;

import com.mediexplain.backend.enums.FeedbackStatus;
import java.time.Instant;
import java.util.UUID;

public record FeedbackResponse(
        UUID id,
        UUID reportId,
        UUID explanationId,
        FeedbackStatus status,
        Instant createdAt
) {}
