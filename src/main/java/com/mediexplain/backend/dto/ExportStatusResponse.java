package com.mediexplain.backend.dto;

import com.mediexplain.backend.enums.JobStatus;
import java.util.UUID;

public record ExportStatusResponse(
        UUID jobId,
        UUID reportId,
        int revisionNumber,
        UUID explanationId,
        JobStatus status,
        String errorCode
) {}
