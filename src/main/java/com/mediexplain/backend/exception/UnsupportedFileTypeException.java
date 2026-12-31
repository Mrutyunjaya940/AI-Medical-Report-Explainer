package com.mediexplain.backend.exception;

public final class UnsupportedFileTypeException extends RuntimeException {
    public UnsupportedFileTypeException() {
        super("Upload a PDF, JPG or PNG file.");
    }

    public UnsupportedFileTypeException(Throwable cause) {
        super("Upload a PDF, JPG or PNG file.", cause);
    }
}
