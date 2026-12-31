package com.mediexplain.backend.exception;

public final class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException() {
        super("The requested resource was not found.");
    }

    public ResourceNotFoundException(Throwable cause) {
        super("The requested resource was not found.", cause);
    }
}
