package com.mediexplain.backend.mapper;

import com.mediexplain.backend.dto.PaginatedResponse;
import java.util.function.Function;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

@Component
public class PaginationMapper {

    public <T, R> PaginatedResponse<R> toResponse(Page<T> page, Function<T, R> mapper) {
        return new PaginatedResponse<>(page.getContent().stream().map(mapper).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
