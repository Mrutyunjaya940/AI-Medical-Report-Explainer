package com.mediexplain.backend.mapper;

import com.mediexplain.backend.dto.ReportResponse;
import com.mediexplain.backend.dto.ReportUploadResponse;
import com.mediexplain.backend.entity.Report;
import org.springframework.stereotype.Component;

@Component
public class ReportMapper {

    public ReportUploadResponse toUploadResponse(Report report) {
        return new ReportUploadResponse(report.getId(), report.getStatus(), report.getCreatedAt());
    }

    public ReportResponse toResponse(Report report) {
        return toResponse(report, null);
    }

    public ReportResponse toResponse(Report report, String publicErrorCode) {
        return new ReportResponse(report.getId(), report.getReportType(), report.getReportDate(),
                report.getStatus(), report.getCurrentRevision(), report.getLockVersion(),
                report.getCreatedAt(), report.getUpdatedAt(), publicErrorCode);
    }
}
