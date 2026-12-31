package com.mediexplain.backend.dto;

import java.util.List;

public record ExplanationContentResponse(
        String overview,
        List<TestExplanationResponse> testExplanations,
        List<String> doctorQuestions,
        List<String> limitations,
        List<ExplanationSourceResponse> sources
) {
    public ExplanationContentResponse {
        testExplanations = List.copyOf(testExplanations);
        doctorQuestions = List.copyOf(doctorQuestions);
        limitations = List.copyOf(limitations);
        sources = List.copyOf(sources);
    }
}
