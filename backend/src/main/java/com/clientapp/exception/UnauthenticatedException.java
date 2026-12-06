package com.clientapp.exception;

import org.springframework.http.HttpStatus;

public class UnauthenticatedException extends ApiException {
    public UnauthenticatedException() {
        super(HttpStatus.UNAUTHORIZED, "Not signed in", "Please sign in.");
    }

    public UnauthenticatedException(String message) {
        super(HttpStatus.UNAUTHORIZED, "Not signed in", message);
    }
}
