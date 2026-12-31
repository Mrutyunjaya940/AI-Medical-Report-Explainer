package com.mediexplain.backend.exception;

import com.mediexplain.backend.dto.FieldErrorResponse;
import com.mediexplain.backend.mapper.ErrorMapper;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@Slf4j
@RequiredArgsConstructor
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private final ErrorMapper mapper;

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (ex instanceof MethodArgumentNotValidException invalid) {
            return respond(ex, status, "VALIDATION_FAILED", "Check the highlighted fields.",
                    mapper.fieldErrors(invalid.getBindingResult()), headers, request);
        }
        if (ex instanceof HttpMessageNotReadableException) {
            return respond(ex, status, "INVALID_REQUEST_BODY", "Check the request body and field types.",
                    List.of(), headers, request);
        }
        if (ex instanceof MaxUploadSizeExceededException) {
            return respond(ex, status, "FILE_TOO_LARGE", new FileTooLargeException().getMessage(),
                    List.of(), headers, request);
        }
        String code = switch (status.value()) {
            case 400 -> "BAD_REQUEST";
            case 404 -> "RESOURCE_NOT_FOUND";
            case 405 -> "METHOD_NOT_ALLOWED";
            case 406 -> "NOT_ACCEPTABLE";
            case 415 -> "UNSUPPORTED_MEDIA_TYPE";
            case 503 -> "SERVICE_UNAVAILABLE";
            default -> status.is5xxServerError() ? "INTERNAL_ERROR" : "HTTP_" + status.value();
        };
        HttpStatus standard = HttpStatus.resolve(status.value());
        String message = status.is5xxServerError() || standard == null
                ? "Unable to complete the request." : standard.getReasonPhrase();
        return respond(ex, status, code, message, List.of(), headers, request);
    }

    @ExceptionHandler(ReportNotFoundException.class)
    public ResponseEntity<Object> handleReportNotFound(ReportNotFoundException ex, WebRequest request) {
        return respond(ex, HttpStatus.NOT_FOUND, "REPORT_NOT_FOUND",
                ex.getMessage(), List.of(), HttpHeaders.EMPTY, request);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Object> handleResourceNotFound(ResourceNotFoundException ex, WebRequest request) {
        return respond(ex, HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND",
                ex.getMessage(), List.of(), HttpHeaders.EMPTY, request);
    }

    @ExceptionHandler(ConsentRequiredException.class)
    public ResponseEntity<Object> handleConsentRequired(ConsentRequiredException ex, WebRequest request) {
        return respond(ex, HttpStatus.FORBIDDEN, "CONSENT_REQUIRED",
                ex.getMessage(), List.of(), HttpHeaders.EMPTY, request);
    }

    @ExceptionHandler(RevisionConflictException.class)
    public ResponseEntity<Object> handleRevisionConflict(RevisionConflictException ex, WebRequest request) {
        return respond(ex, HttpStatus.CONFLICT, "REVISION_CONFLICT",
                ex.getMessage(), List.of(), HttpHeaders.EMPTY, request);
    }

    @ExceptionHandler(InvalidFileException.class)
    public ResponseEntity<Object> handleInvalidFile(InvalidFileException ex, WebRequest request) {
        return respond(ex, HttpStatus.BAD_REQUEST, "INVALID_FILE",
                ex.getMessage(), List.of(), HttpHeaders.EMPTY, request);
    }

    @ExceptionHandler(UnsupportedFileTypeException.class)
    public ResponseEntity<Object> handleUnsupportedFileType(UnsupportedFileTypeException ex, WebRequest request) {
        return respond(ex, HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_FILE_TYPE",
                ex.getMessage(), List.of(), HttpHeaders.EMPTY, request);
    }

    @ExceptionHandler(FileTooLargeException.class)
    public ResponseEntity<Object> handleFileTooLarge(FileTooLargeException ex, WebRequest request) {
        return respond(ex, HttpStatus.PAYLOAD_TOO_LARGE, "FILE_TOO_LARGE",
                ex.getMessage(), List.of(), HttpHeaders.EMPTY, request);
    }

    @ExceptionHandler(ReportProcessingException.class)
    public ResponseEntity<Object> handleReportProcessing(ReportProcessingException ex, WebRequest request) {
        return respond(ex, HttpStatus.UNPROCESSABLE_ENTITY, "REPORT_PROCESSING_FAILED",
                ex.getMessage(), List.of(), HttpHeaders.EMPTY, request);
    }

    @ExceptionHandler(AiGenerationException.class)
    public ResponseEntity<Object> handleAiGeneration(AiGenerationException ex, WebRequest request) {
        return respond(ex, HttpStatus.BAD_GATEWAY, "AI_GENERATION_FAILED",
                ex.getMessage(), List.of(), HttpHeaders.EMPTY, request);
    }

    @ExceptionHandler(StorageUnavailableException.class)
    public ResponseEntity<Object> handleStorageUnavailable(StorageUnavailableException ex, WebRequest request) {
        return respond(ex, HttpStatus.SERVICE_UNAVAILABLE, "STORAGE_UNAVAILABLE",
                ex.getMessage(), List.of(), HttpHeaders.EMPTY, request);
    }

    @ExceptionHandler(AuthenticationRequiredException.class)
    public ResponseEntity<Object> handleAuthenticationRequired(AuthenticationRequiredException ex, WebRequest request) {
        return respond(ex, HttpStatus.UNAUTHORIZED, "AUTHENTICATION_REQUIRED",
                ex.getMessage(), List.of(), HttpHeaders.EMPTY, request);
    }

    @ExceptionHandler(PermissionDeniedException.class)
    public ResponseEntity<Object> handlePermissionDenied(PermissionDeniedException ex, WebRequest request) {
        return respond(ex, HttpStatus.FORBIDDEN, "ACCESS_DENIED",
                ex.getMessage(), List.of(), HttpHeaders.EMPTY, request);
    }

    @ExceptionHandler({OptimisticLockingFailureException.class, jakarta.persistence.OptimisticLockException.class})
    public ResponseEntity<Object> conflict(Exception ex, WebRequest request) {
        return handleRevisionConflict(new RevisionConflictException(ex), request);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Object> authentication(AuthenticationException ex, WebRequest request) {
        return handleAuthenticationRequired(new AuthenticationRequiredException(ex), request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Object> accessDenied(AccessDeniedException ex, WebRequest request) {
        return handlePermissionDenied(new PermissionDeniedException(ex), request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> unexpected(Exception ex, WebRequest request) {
        return respond(ex, HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Unable to complete the request.", List.of(), HttpHeaders.EMPTY, request);
    }

    private ResponseEntity<Object> respond(Exception ex, HttpStatusCode status, String code,
            String message, List<FieldErrorResponse> fields, HttpHeaders headers, WebRequest request) {
        ServletWebRequest servlet = (ServletWebRequest) request;
        if (servlet.getResponse() != null && servlet.getResponse().isCommitted()) return null;
        UUID requestId = UUID.randomUUID();
        if (status.is5xxServerError()) {
            log.error("Request {} failed with {} ({})", requestId, code, ex.getClass().getName());
        }
        HttpHeaders outgoing = new HttpHeaders();
        outgoing.putAll(headers);
        outgoing.set("X-Request-ID", requestId.toString());
        outgoing.setCacheControl("no-store");
        outgoing.setContentType(MediaType.APPLICATION_JSON);
        var response = mapper.toResponse(status.value(), code, message,
                servlet.getRequest().getRequestURI(), requestId, fields);
        return new ResponseEntity<>(response, outgoing, status);
    }
}
