package com.mediexplain.backend.exception;

public final class RevisionConflictException extends RuntimeException {
    public RevisionConflictException() {
        super("The report changed. Reload it before trying again.");
    }

    public RevisionConflictException(Throwable cause) {
        super("The report changed. Reload it before trying again.", cause);
    }
}
