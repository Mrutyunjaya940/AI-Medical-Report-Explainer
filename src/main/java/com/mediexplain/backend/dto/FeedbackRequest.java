package com.mediexplain.backend.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record FeedbackRequest(
        UUID explanationId,
        @NotBlank @jakarta.validation.constraints.Size(max=64) String category,
        @jakarta.validation.constraints.Size(max=2000) String comment
) {}
