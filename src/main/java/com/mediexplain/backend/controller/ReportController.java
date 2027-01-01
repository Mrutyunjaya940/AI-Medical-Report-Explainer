package com.mediexplain.backend.controller;

import com.mediexplain.backend.dto.*;
import com.mediexplain.backend.enums.FileKind;
import com.mediexplain.backend.service.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/reports")
@RequiredArgsConstructor
public class ReportController {
    private final ReportService reports;
    private final ReviewService review;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ReportUploadResponse upload(@RequestPart("file") MultipartFile file,
            @RequestHeader(value="Idempotency-Key",required=false) @Pattern(regexp="[A-Za-z0-9._-]{1,128}") String key) {
        return reports.upload(file,key);
    }

    @GetMapping
    public PaginatedResponse<ReportResponse> history(@RequestParam(defaultValue="0") @Min(0) int page,
            @RequestParam(defaultValue="20") @Min(1) @Max(100) int size) {
        return reports.history(page,size);
    }

    @GetMapping("/{id}")
    public ReportResponse get(@PathVariable UUID id) { return reports.get(id); }

    @GetMapping("/{id}/document")
    public ResponseEntity<byte[]> original(@PathVariable UUID id) {
        return download(reports.download(id,FileKind.ORIGINAL,null),"report");
    }

    @GetMapping("/{id}/summary")
    public ResponseEntity<byte[]> summary(@PathVariable UUID id, @RequestParam(required=false) UUID explanationId) {
        return download(reports.download(id,FileKind.SUMMARY,explanationId),"summary.txt");
    }

    private ResponseEntity<byte[]> download(ReportService.Download file, String name) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(name).build().toString())
                .contentType(MediaType.parseMediaType(file.mime())).body(file.bytes());
    }

    @GetMapping("/{id}/observations")
    public ObservationListResponse observations(@PathVariable UUID id) { return review.list(id); }

    @PatchMapping("/{id}/observations")
    public ObservationListResponse correct(@PathVariable UUID id, @Valid @RequestBody ObservationUpdateRequest request) {
        return review.correct(id, request);
    }

    @PostMapping("/{id}/confirm")
    public ReportResponse confirm(@PathVariable UUID id, @Valid @RequestBody ConfirmRevisionRequest request) {
        return review.confirm(id,request);
    }

    @PostMapping("/{id}/feedback")
    public FeedbackResponse feedback(@PathVariable UUID id, @Valid @RequestBody FeedbackRequest request) {
        return reports.feedback(id,request);
    }
}
