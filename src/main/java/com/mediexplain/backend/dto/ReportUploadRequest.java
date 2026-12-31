package com.mediexplain.backend.dto;

import jakarta.validation.constraints.NotNull;
import org.springframework.web.multipart.MultipartFile;

public record ReportUploadRequest(
        @NotNull MultipartFile file
) {}
