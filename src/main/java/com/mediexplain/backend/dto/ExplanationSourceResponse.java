package com.mediexplain.backend.dto;

import java.time.Instant;

public record ExplanationSourceResponse(
        String citationKey,
        String title,
        String publisher,
        String sourceUrl,
        String version,
        Instant reviewedAt
) {}
