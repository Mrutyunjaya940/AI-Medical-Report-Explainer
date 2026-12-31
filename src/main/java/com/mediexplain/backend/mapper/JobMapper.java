package com.mediexplain.backend.mapper;

import com.mediexplain.backend.dto.ExplanationJobResponse;
import com.mediexplain.backend.dto.ExportStatusResponse;
import com.mediexplain.backend.entity.Explanation;
import com.mediexplain.backend.entity.ProcessingJob;
import com.mediexplain.backend.enums.JobType;
import org.springframework.stereotype.Component;

@Component
public class JobMapper {

    public ExportStatusResponse toExportResponse(ProcessingJob job) {
        if (job.getJobType() != JobType.EXPORT) {
            throw new IllegalArgumentException("Expected an export job");
        }
        return new ExportStatusResponse(job.getId(), job.getReportId(), job.getRevisionNumber(),
                job.getExplanationId(), job.getStatus(), job.getLastErrorCode());
    }

    public ExplanationJobResponse toExplanationResponse(ProcessingJob job, Explanation explanation) {
        if (job.getJobType() != JobType.EXPLAIN || !explanation.getId().equals(job.getExplanationId())
                || !explanation.getReportId().equals(job.getReportId())
                || !explanation.getRevisionNumber().equals(job.getRevisionNumber())) {
            throw new IllegalArgumentException("Job does not match explanation");
        }
        return new ExplanationJobResponse(job.getId(), explanation.getId(), job.getReportId(),
                job.getRevisionNumber(), explanation.getLanguage().getCode(), explanation.getStatus());
    }
}
