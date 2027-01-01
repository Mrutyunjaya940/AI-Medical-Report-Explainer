package com.mediexplain.backend.service;

import com.mediexplain.backend.entity.*;
import com.mediexplain.backend.enums.Language;
import com.mediexplain.backend.exception.AiGenerationException;
import com.mediexplain.backend.repository.KnowledgePassageRepository;
import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class PassageSelector {
    private final KnowledgePassageRepository passages;
    private final ObjectMapper json;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

    public record Selection(UUID observation, UUID passage) {}

    // Never prompt with a document, an identifier, a user-entered label or free-form notes.
    public List<Selection> select(Explanation result, List<Observation> rows) throws IOException, InterruptedException {
        if (rows.isEmpty() || rows.size()>50) throw new AiGenerationException();
        List<List<KnowledgePassage>> options = new ArrayList<>();
        List<Object> input = new ArrayList<>();
        for (var row : rows) {
            var choices = candidates(row,result.getLanguage());
            options.add(choices);
            input.add(Map.of("comparison",row.getComparisonStatus().name(),
                    "passages",choices.stream().map(KnowledgePassage::getContent).toList()));
        }
        var tags = http.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:11434/api/tags"))
                .timeout(Duration.ofSeconds(5)).build(),HttpResponse.BodyHandlers.ofString());
        boolean found = false;
        for (var tag : json.readTree(tags.body()).path("models")) {
            if (result.getModelIdentifier().equals(tag.path("name").asString())
                    && result.getModelDigest().equals(tag.path("digest").asString())) found=true;
        }
        if (!found) throw new AiGenerationException();
        var prompt = "For each row choose the most relevant general educational passage. "
                + "Return only JSON with a choices array of zero-based integer indices in row order. "
                + json.writeValueAsString(input);
        if (prompt.length()>32000) throw new AiGenerationException();
        var payload = json.writeValueAsString(Map.of("model",result.getModelIdentifier(),"prompt",prompt,
                "stream",false,"format","json","options",Map.of("temperature",0,"num_predict",512)));
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:11434/api/generate"))
                .timeout(Duration.ofSeconds(90)).header("Content-Type","application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload)).build();
        var response = http.send(request,HttpResponse.BodyHandlers.ofString());
        if (response.statusCode()!=200) throw new IOException("Model unavailable");
        var choices = json.readTree(json.readTree(response.body()).path("response").asString()).path("choices");
        if (!choices.isArray() || choices.size()!=rows.size()) throw new AiGenerationException();
        List<Selection> selected = new ArrayList<>();
        for (int i=0; i<rows.size(); i++) {
            var choice = choices.get(i);
            if (!choice.isInt() || choice.intValue()<0 || choice.intValue()>=options.get(i).size())
                throw new AiGenerationException();
            selected.add(new Selection(rows.get(i).getId(),options.get(i).get(choice.intValue()).getId()));
        }
        return selected;
    }

    public List<KnowledgePassage> candidates(Observation row, Language language) {
        if (row.getRequiresReview() || row.getTestId()==null) throw new AiGenerationException();
        var choices = passages.findApprovedForTest(row.getTestId(),language).stream().limit(4).toList();
        if (choices.isEmpty()) throw new AiGenerationException();
        return choices;
    }
}
