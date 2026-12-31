package com.mediexplain.backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record UserPreferenceRequest(
        @NotNull @Pattern(regexp = "en|hi|or") String preferredLanguage
) {}
