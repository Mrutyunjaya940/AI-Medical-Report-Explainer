package com.mediexplain.backend.dto;

import com.mediexplain.backend.enums.ConsentAction;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ConsentRequest(
        @NotBlank String purpose,
        @NotBlank String noticeVersion,
        @NotNull ConsentAction action
) {}
