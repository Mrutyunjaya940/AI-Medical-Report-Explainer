package com.mediexplain.backend.dto;

import com.mediexplain.backend.enums.ExtractionMethod;
import java.util.List;
import java.util.UUID;

public record ReportPageResponse(
        UUID id,
        int pageNumber,
        ExtractionMethod extractionMethod,
        List<String> warnings
) {
    public ReportPageResponse {
        warnings = List.copyOf(warnings);
    }
}
