package com.mediexplain.backend.exception;

import com.mediexplain.backend.dto.UserPreferenceRequest;
import com.mediexplain.backend.mapper.ErrorMapper;
import jakarta.validation.Valid;
import org.junit.jupiter.api.Test;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class GlobalExceptionHandlerTest {
    @RestController
    static class Probe {
        @PostMapping("/preferences")
        void preferences(@Valid @RequestBody UserPreferenceRequest request) {}

        @GetMapping("/failure/{kind}")
        void failure(@PathVariable("kind") String kind) {
            throw switch (kind) {
                case "ReportNotFound" -> new ReportNotFoundException(new RuntimeException("sensitive"));
                case "ResourceNotFound" -> new ResourceNotFoundException(new RuntimeException("sensitive"));
                case "ConsentRequired" -> new ConsentRequiredException(new RuntimeException("sensitive"));
                case "RevisionConflict" -> new RevisionConflictException(new RuntimeException("sensitive"));
                case "InvalidFile" -> new InvalidFileException(new RuntimeException("sensitive"));
                case "UnsupportedFileType" -> new UnsupportedFileTypeException(new RuntimeException("sensitive"));
                case "FileTooLarge" -> new FileTooLargeException(new RuntimeException("sensitive"));
                case "ReportProcessing" -> new ReportProcessingException(new RuntimeException("sensitive"));
                case "AiGeneration" -> new AiGenerationException(new RuntimeException("sensitive"));
                case "StorageUnavailable" -> new StorageUnavailableException(new RuntimeException("sensitive"));
                case "AuthenticationRequired" -> new AuthenticationRequiredException(new RuntimeException("sensitive"));
                case "PermissionDenied" -> new PermissionDeniedException(new RuntimeException("sensitive"));
                case "upload" -> new MaxUploadSizeExceededException(10);
                case "conflict" -> new OptimisticLockingFailureException("sensitive");
                default -> new IllegalStateException("sensitive");
            };
        }
    }

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new Probe())
            .setControllerAdvice(new GlobalExceptionHandler(new ErrorMapper())).build();

    @Test
    void invalidFieldsOmitRejectedValues() throws Exception {
        mvc.perform(post("/preferences").contentType(MediaType.APPLICATION_JSON)
                .content("{\"preferredLanguage\":\"sensitive\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("preferredLanguage"))
                .andExpect(content().string(not(containsString("sensitive"))));
    }

    @Test
    void malformedJsonIsAClientError() throws Exception {
        mvc.perform(post("/preferences").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"));
    }

    @Test
    void preservesAllowedMethods() throws Exception {
        mvc.perform(get("/preferences")).andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", containsString("POST")));
    }

    @Test
    void handlesDomainAndFrameworkFailures() throws Exception {
        check("ReportNotFound", 404, "REPORT_NOT_FOUND");
        check("ResourceNotFound", 404, "RESOURCE_NOT_FOUND");
        check("ConsentRequired", 403, "CONSENT_REQUIRED");
        check("RevisionConflict", 409, "REVISION_CONFLICT");
        check("InvalidFile", 400, "INVALID_FILE");
        check("UnsupportedFileType", 415, "UNSUPPORTED_FILE_TYPE");
        check("FileTooLarge", 413, "FILE_TOO_LARGE");
        check("ReportProcessing", 422, "REPORT_PROCESSING_FAILED");
        check("AiGeneration", 502, "AI_GENERATION_FAILED");
        check("StorageUnavailable", 503, "STORAGE_UNAVAILABLE");
        check("AuthenticationRequired", 401, "AUTHENTICATION_REQUIRED");
        check("PermissionDenied", 403, "ACCESS_DENIED");
        check("upload", 413, "FILE_TOO_LARGE");
        check("conflict", 409, "REVISION_CONFLICT");
        check("unexpected", 500, "INTERNAL_ERROR");
    }

    private void check(String kind, int expectedStatus, String code) throws Exception {
        String path = "/failure/" + kind;
        mvc.perform(get(path).queryParam("q", "sensitive"))
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath("$.status").value(expectedStatus))
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.path").value(path))
                .andExpect(header().exists("X-Request-ID"))
                .andExpect(result -> jsonPath("$.requestId")
                        .value(result.getResponse().getHeader("X-Request-ID")).match(result))
                .andExpect(content().string(not(containsString("sensitive"))));
    }
}
