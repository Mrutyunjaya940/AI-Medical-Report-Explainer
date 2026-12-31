package com.mediexplain.backend.dto;

import com.mediexplain.backend.enums.ConsentAction;
import java.time.Instant;
import java.util.UUID;

public record ConsentResponse(
        UUID id,
        String purpose,
        String noticeVersion,
        ConsentAction action,
        Instant occurredAt
) {}
