package com.mediexplain.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ObservationCorrectionRequest(
        @NotNull UUID observationId,
        @NotBlank String originalTestName,
        @NotBlank String rawValue,
        String rawUnit,
        String rawReferenceRange,
        @NotNull Boolean reviewed
) {}
