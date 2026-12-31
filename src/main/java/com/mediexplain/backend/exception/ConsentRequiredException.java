package com.mediexplain.backend.exception;

public final class ConsentRequiredException extends RuntimeException {
    public ConsentRequiredException() {
        super("Consent is required before processing this report.");
    }

    public ConsentRequiredException(Throwable cause) {
        super("Consent is required before processing this report.", cause);
    }
}
