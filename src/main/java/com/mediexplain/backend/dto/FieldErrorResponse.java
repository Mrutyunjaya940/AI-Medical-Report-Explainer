package com.mediexplain.backend.dto;



public record FieldErrorResponse(
        String field,
        String message
) {}
