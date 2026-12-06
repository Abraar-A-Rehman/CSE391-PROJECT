package com.clientapp.exception;

import org.springframework.http.HttpStatus;

public class TooManyAttemptsException extends ApiException {
    public TooManyAttemptsException(String message) {
        super(HttpStatus.TOO_MANY_REQUESTS, "Too many attempts", message);
    }
}
