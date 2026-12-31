package com.mediexplain.backend.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record FeedbackRequest(
        UUID explanationId,
        @NotBlank String category,
        String comment
) {}
