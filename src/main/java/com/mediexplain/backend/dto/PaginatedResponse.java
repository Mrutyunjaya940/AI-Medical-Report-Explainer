package com.mediexplain.backend.dto;

import java.util.List;

public record PaginatedResponse<T>(
        List<T> items,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    public PaginatedResponse {
        items = List.copyOf(items);
    }
}
