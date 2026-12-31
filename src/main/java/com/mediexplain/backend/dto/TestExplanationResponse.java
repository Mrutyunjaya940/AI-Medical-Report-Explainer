package com.mediexplain.backend.dto;

import java.util.List;
import java.util.UUID;

public record TestExplanationResponse(
        UUID observationId,
        String explanation,
        List<String> citationKeys
) {
    public TestExplanationResponse {
        citationKeys = List.copyOf(citationKeys);
    }
}
