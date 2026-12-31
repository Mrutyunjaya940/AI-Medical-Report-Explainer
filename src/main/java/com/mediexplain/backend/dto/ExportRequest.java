package com.mediexplain.backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.UUID;

public record ExportRequest(
        @NotNull UUID explanationId,
        @NotNull @Positive Integer revisionNumber
) {}
