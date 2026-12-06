package com.clientapp.exception;

import org.springframework.http.HttpStatus;

/** Base class for expected, user-facing errors. Message is safe to show to the user. */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String title;

    protected ApiException(HttpStatus status, String title, String message) {
        super(message);
        this.status = status;
        this.title = title;
    }

    public HttpStatus getStatus() { return status; }
    public String getTitle() { return title; }
}
