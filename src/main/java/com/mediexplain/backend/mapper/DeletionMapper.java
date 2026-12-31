package com.mediexplain.backend.mapper;

import com.mediexplain.backend.dto.DeletionRequestResponse;
import com.mediexplain.backend.entity.DeletionRequest;
import org.springframework.stereotype.Component;

@Component
public class DeletionMapper {

    public DeletionRequestResponse toResponse(DeletionRequest request) {
        return new DeletionRequestResponse(request.getId(), request.getScope(), request.getStatus(),
                request.getRequestedAt(), request.getCompletedAt(), request.getLastErrorCode());
    }
}
