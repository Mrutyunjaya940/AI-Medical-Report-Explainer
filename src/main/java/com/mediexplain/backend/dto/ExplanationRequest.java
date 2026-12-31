package com.mediexplain.backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record ExplanationRequest(
        @NotNull @Positive Integer revisionNumber,
        @NotNull @PositiveOrZero Long lockVersion,
        @NotNull @Pattern(regexp = "en|hi|or") String language
) {}
