package com.mediexplain.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ObservationCorrectionRequest(
        @NotNull UUID observationId,
        @NotBlank @jakarta.validation.constraints.Size(max=128) String originalTestName,
        @NotBlank @jakarta.validation.constraints.Size(max=128) String rawValue,
        @jakarta.validation.constraints.Size(max=128) String rawUnit,
        @jakarta.validation.constraints.Size(max=128) String rawReferenceRange,
        @NotNull Boolean reviewed
) {}
