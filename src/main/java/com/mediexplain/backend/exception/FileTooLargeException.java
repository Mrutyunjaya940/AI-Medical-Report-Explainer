package com.mediexplain.backend.exception;

public final class FileTooLargeException extends RuntimeException {
    public FileTooLargeException() {
        super("The upload exceeds the size limit.");
    }

    public FileTooLargeException(Throwable cause) {
        super("The upload exceeds the size limit.", cause);
    }
}
