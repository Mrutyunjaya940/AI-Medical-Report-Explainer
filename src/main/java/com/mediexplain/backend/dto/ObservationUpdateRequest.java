package com.mediexplain.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public record ObservationUpdateRequest(
        @NotNull @Positive Integer revisionNumber,
        @NotNull @PositiveOrZero Long lockVersion,
        @NotEmpty @jakarta.validation.constraints.Size(max=100) List<@NotNull @Valid ObservationCorrectionRequest> corrections
) {
    public ObservationUpdateRequest {
        if (corrections != null) corrections = Collections.unmodifiableList(new ArrayList<>(corrections));
    }
}
