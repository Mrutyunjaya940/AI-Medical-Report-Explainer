package com.mediexplain.backend.exception;

public final class PermissionDeniedException extends RuntimeException {
    public PermissionDeniedException() {
        super("You do not have permission to perform this action.");
    }

    public PermissionDeniedException(Throwable cause) {
        super("You do not have permission to perform this action.", cause);
    }
}
