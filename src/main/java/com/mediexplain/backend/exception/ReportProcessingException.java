package com.mediexplain.backend.exception;

public final class ReportProcessingException extends RuntimeException {
    public ReportProcessingException() {
        super("Unable to process this report.");
    }

    public ReportProcessingException(Throwable cause) {
        super("Unable to process this report.", cause);
    }
}
