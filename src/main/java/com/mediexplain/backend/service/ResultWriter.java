package com.mediexplain.backend.service;

import com.mediexplain.backend.dto.*;
import com.mediexplain.backend.entity.*;
import com.mediexplain.backend.enums.*;
import com.mediexplain.backend.exception.*;
import com.mediexplain.backend.mapper.*;
import com.mediexplain.backend.repository.*;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
public class ResultWriter {
    private final EntityManager em;
    private final PassageSelector selector;
    private final ExplanationService explanations;
    private final FileStore storage;

    public void publish(Report report, Explanation result, List<Observation> rows, List<PassageSelector.Selection> selected) {
        if (rows.isEmpty() || rows.size()!=selected.size()) throw new AiGenerationException();
        Map<UUID,String> keys = new LinkedHashMap<>();
        List<Object> tests = new ArrayList<>();
        for (int i=0; i<rows.size(); i++) {
            var row = rows.get(i);
            var pick = selected.get(i);
            if (!row.getId().equals(pick.observation())) throw new AiGenerationException();
            var passage = selector.candidates(row,result.getLanguage()).stream()
                    .filter(p -> p.getId().equals(pick.passage())).findFirst().orElseThrow(AiGenerationException::new);
            String key = keys.computeIfAbsent(passage.getId(),id -> "S" + (keys.size()+1));
            tests.add(Map.of("observationId",row.getId().toString(),"explanation",passage.getContent(),
                    "citationKeys",List.of(key)));
        }
        keys.forEach((id,key) -> {
            var source = new ExplanationSource();
            source.setExplanationId(result.getId());
            source.setPassageId(id);
            source.setCitationKey(key);
            em.persist(source);
        });
        var labels = switch (result.getLanguage()) {
            case ENGLISH -> List.of("About the tests on your report","What do these results mean for me?","Educational information only. This is not a diagnosis.");
            case HINDI -> List.of("आपकी रिपोर्ट की जाँचें","इन परिणामों का मेरे लिए क्या मतलब है?","यह केवल जानकारी है, निदान नहीं।");
            case ODIA -> List.of("ଆପଣଙ୍କ ରିପୋର୍ଟର ପରୀକ୍ଷାଗୁଡ଼ିକ","ଏହି ଫଳାଫଳ ମୋ ପାଇଁ କ’ଣ ସୂଚାଏ?","ଏହା କେବଳ ସୂଚନା, ରୋଗ ନିର୍ଣ୍ଣୟ ନୁହେଁ।");
        };
        result.setStructuredOutput(Map.of("overview",labels.get(0),"testExplanations",tests,
                "doctorQuestions",List.of(labels.get(1)),"limitations",List.of(labels.get(2))));
        result.setValidationResults(Map.of("approvedPassagesOnly",true,"observations",rows.size()));
        result.setCompletedAt(Instant.now());
        result.setStatus(ExplanationStatus.VALIDATED);
        report.setStatus(ReportStatus.READY);
    }

    public void export(Report report, Explanation result, List<Observation> rows) {
        if (result.getStatus()!=ExplanationStatus.VALIDATED) throw new AiGenerationException();
        var content = explanations.response(report,result).content();
        var text = new StringJoiner("\n\n").add(content.overview());
        for (var item : content.testExplanations()) {
            var row = rows.stream().filter(o -> o.getId().equals(item.observationId())).findFirst().orElseThrow();
            text.add(row.getOriginalTestName() + "  " + row.getRawValue() + " " + Objects.toString(row.getRawUnit(),"")
                    + "\n" + item.explanation() + " " + item.citationKeys());
        }
        content.doctorQuestions().forEach(text::add);
        content.limitations().forEach(text::add);
        content.sources().forEach(s -> text.add(s.citationKey()+" "+s.title()+" "+s.sourceUrl()));
        var file = new ReportFile();
        file.setKind(FileKind.SUMMARY);
        file.setReportId(report.getId());
        file.setExplanationId(result.getId());
        file.setRevisionNumber(result.getRevisionNumber());
        file.setMimeType("text/plain;charset=UTF-8");
        storage.save(file,text.toString().getBytes(StandardCharsets.UTF_8));
    }
}
