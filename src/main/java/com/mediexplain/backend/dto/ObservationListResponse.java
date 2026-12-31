package com.mediexplain.backend.dto;

import java.util.List;
import java.util.UUID;

public record ObservationListResponse(
        UUID reportId,
        int revisionNumber,
        long lockVersion,
        List<ReportPageResponse> pages,
        List<ObservationResponse> observations
) {
    public ObservationListResponse {
        pages = List.copyOf(pages);
        observations = List.copyOf(observations);
    }
}
