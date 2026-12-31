package com.mediexplain.backend.dto;

import com.mediexplain.backend.enums.DeletionScope;
import com.mediexplain.backend.enums.DeletionStatus;
import java.time.Instant;
import java.util.UUID;

public record DeletionRequestResponse(
        UUID requestId,
        DeletionScope scope,
        DeletionStatus status,
        Instant requestedAt,
        Instant completedAt,
        String errorCode
) {}
