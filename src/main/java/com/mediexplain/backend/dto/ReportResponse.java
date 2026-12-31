package com.mediexplain.backend.dto;

import com.mediexplain.backend.enums.ReportStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record ReportResponse(
        UUID id,
        String reportType,
        LocalDate reportDate,
        ReportStatus status,
        int currentRevision,
        long lockVersion,
        Instant createdAt,
        Instant updatedAt,
        String errorCode
) {}
