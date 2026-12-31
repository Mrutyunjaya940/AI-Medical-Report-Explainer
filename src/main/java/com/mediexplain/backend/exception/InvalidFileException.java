package com.mediexplain.backend.exception;

public final class InvalidFileException extends RuntimeException {
    public InvalidFileException() {
        super("Select a readable report file.");
    }

    public InvalidFileException(Throwable cause) {
        super("Select a readable report file.", cause);
    }
}
