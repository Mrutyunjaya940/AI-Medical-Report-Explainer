package com.mediexplain.backend.mapper;

import com.mediexplain.backend.dto.ApiErrorResponse;
import com.mediexplain.backend.dto.FieldErrorResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.validation.BindingResult;

@Component
public class ErrorMapper {

    // Only public messages go into the response. Never include rejected values or exceptions.
    public ApiErrorResponse toResponse(int status, String code, String publicMessage,
                                       String path, UUID requestId, List<FieldErrorResponse> errors) {
        return new ApiErrorResponse(status, code, publicMessage, Instant.now(), path, requestId, errors);
    }

    public List<FieldErrorResponse> fieldErrors(BindingResult result) {
        return result.getFieldErrors().stream()
                .map(error -> new FieldErrorResponse(error.getField(), "Invalid value"))
                .toList();
    }
}
