package com.mediexplain.backend.controller;

import com.mediexplain.backend.dto.*;
import com.mediexplain.backend.service.ExplanationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/reports/{id}")
@RequiredArgsConstructor
public class ExplanationController {
    private final ExplanationService service;

    @PostMapping("/explanations")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ExplanationJobResponse queue(@PathVariable UUID id, @Valid @RequestBody ExplanationRequest request) {
        return service.queue(id,request);
    }

    @GetMapping("/explanations/latest")
    public ExplanationResponse latest(@PathVariable UUID id,
            @RequestParam(defaultValue="en") @Pattern(regexp="en|hi|or") String language) {
        return service.latest(id,language);
    }

    @GetMapping("/explanations/{explanationId}")
    public ExplanationResponse status(@PathVariable UUID id, @PathVariable UUID explanationId) {
        return service.status(id,explanationId);
    }

    @PostMapping("/exports")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ExportStatusResponse export(@PathVariable UUID id, @Valid @RequestBody ExportRequest request) {
        return service.export(id,request);
    }
}
