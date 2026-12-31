package com.mediexplain.backend.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ApiErrorResponse(
        int status,
        String code,
        String message,
        Instant timestamp,
        String path,
        UUID requestId,
        List<FieldErrorResponse> fieldErrors
) {
    public ApiErrorResponse {
        fieldErrors = List.copyOf(fieldErrors);
    }
}
