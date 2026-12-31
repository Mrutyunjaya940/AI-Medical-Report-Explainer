package com.mediexplain.backend.mapper;

import com.mediexplain.backend.dto.ObservationListResponse;
import com.mediexplain.backend.dto.ObservationResponse;
import com.mediexplain.backend.dto.ReportPageResponse;
import com.mediexplain.backend.dto.SourceBoxResponse;
import com.mediexplain.backend.entity.Observation;
import com.mediexplain.backend.entity.Report;
import com.mediexplain.backend.entity.ReportPage;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ObservationMapper {

    public ObservationListResponse toListResponse(Report report, List<ReportPage> pages,
                                                   List<Observation> observations) {
        if (pages.stream().anyMatch(p -> !report.getId().equals(p.getReportId()))
                || observations.stream().anyMatch(o -> !report.getId().equals(o.getReportId())
                || !report.getCurrentRevision().equals(o.getRevisionNumber()))) {
            throw new IllegalArgumentException("Review data does not match current report");
        }
        return new ObservationListResponse(report.getId(), report.getCurrentRevision(), report.getLockVersion(),
                pages.stream().map(this::toPageResponse).toList(),
                observations.stream().map(this::toResponse).toList());
    }

    public ReportPageResponse toPageResponse(ReportPage page) {
        return new ReportPageResponse(page.getId(), page.getPageNumber(), page.getExtractionMethod(),
                warnings(page.getWarnings()));
    }

    public ObservationResponse toResponse(Observation o) {
        return new ObservationResponse(o.getId(), o.getOriginalTestName(), o.getRawValue(),
                decimal(o.getNumericValue()), o.getValueQualifier(), o.getQualitativeValue(),
                o.getRawUnit(), o.getNormalizedUnit(), o.getRawReferenceRange(), decimal(o.getRangeLow()),
                decimal(o.getRangeHigh()), o.getLowInclusive(), o.getHighInclusive(), o.getReferenceContext(),
                o.getLabFlag(), o.getComparisonStatus(), o.getSourcePageId(), box(o.getSourceBbox()),
                o.getRequiresReview(), o.getReviewedAt(), warnings(o.getWarnings()));
    }

    private String decimal(BigDecimal value) {
        return value == null ? null : value.toPlainString();
    }

    private List<String> warnings(List<Object> warnings) {
        return warnings.stream().map(w -> {
            if (w instanceof String text) return text;
            if (w instanceof Map<?, ?> map && map.get("message") instanceof String text) return text;
            return "Review this result against the original report.";
        }).toList();
    }

    private SourceBoxResponse box(Map<String, Object> data) {
        if (data == null) return null;
        double[] values = new double[6];
        String[] keys = {"x", "y", "width", "height", "pageWidth", "pageHeight"};
        for (int i = 0; i < keys.length; i++) {
            if (!(data.get(keys[i]) instanceof Number n) || !Double.isFinite(n.doubleValue())) return null;
            values[i] = n.doubleValue();
        }
        var box = new SourceBoxResponse(values[0], values[1], values[2], values[3], values[4], values[5]);
        if (box.x() < 0 || box.y() < 0 || box.width() <= 0 || box.height() <= 0
                || box.x() + box.width() > box.pageWidth() || box.y() + box.height() > box.pageHeight()) {
            return null;
        }
        return box;
    }
}
