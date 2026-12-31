package com.mediexplain.backend.dto;

import com.mediexplain.backend.enums.ReportStatus;
import java.time.Instant;
import java.util.UUID;

public record ReportUploadResponse(
        UUID reportId,
        ReportStatus status,
        Instant createdAt
) {}
