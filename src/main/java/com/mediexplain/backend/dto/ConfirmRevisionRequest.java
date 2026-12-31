package com.mediexplain.backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record ConfirmRevisionRequest(
        @NotNull @Positive Integer revisionNumber,
        @NotNull @PositiveOrZero Long lockVersion
) {}
