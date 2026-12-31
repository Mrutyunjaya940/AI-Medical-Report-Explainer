package com.mediexplain.backend.exception;

public final class AuthenticationRequiredException extends RuntimeException {
    public AuthenticationRequiredException() {
        super("Sign in to continue.");
    }

    public AuthenticationRequiredException(Throwable cause) {
        super("Sign in to continue.", cause);
    }
}
