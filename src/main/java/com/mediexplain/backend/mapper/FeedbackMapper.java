package com.mediexplain.backend.mapper;

import com.mediexplain.backend.dto.FeedbackRequest;
import com.mediexplain.backend.dto.FeedbackResponse;
import com.mediexplain.backend.entity.Feedback;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class FeedbackMapper {

    public Feedback toEntity(UUID authenticatedUserId, UUID reportId, FeedbackRequest request) {
        Feedback feedback = new Feedback();
        feedback.setUserId(authenticatedUserId);
        feedback.setReportId(reportId);
        feedback.setExplanationId(request.explanationId());
        feedback.setCategory(request.category());
        feedback.setComment(request.comment());
        return feedback;
    }

    public FeedbackResponse toResponse(Feedback feedback) {
        return new FeedbackResponse(feedback.getId(), feedback.getReportId(), feedback.getExplanationId(),
                feedback.getStatus(), feedback.getCreatedAt());
    }
}
