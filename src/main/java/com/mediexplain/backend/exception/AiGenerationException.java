package com.mediexplain.backend.exception;

public final class AiGenerationException extends RuntimeException {
    public AiGenerationException() {
        super("Unable to generate an explanation.");
    }

    public AiGenerationException(Throwable cause) {
        super("Unable to generate an explanation.", cause);
    }
}
