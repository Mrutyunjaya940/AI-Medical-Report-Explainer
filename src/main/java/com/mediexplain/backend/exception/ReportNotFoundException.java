package com.mediexplain.backend.exception;

public final class ReportNotFoundException extends RuntimeException {
    public ReportNotFoundException() {
        super("Report not found.");
    }

    public ReportNotFoundException(Throwable cause) {
        super("Report not found.", cause);
    }
}
