package com.mediexplain.backend.dto;

import com.mediexplain.backend.enums.UserStatus;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String preferredLanguage,
        UserStatus status
) {}
