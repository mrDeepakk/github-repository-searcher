package com.deepak.githubsearcher.exception;

import org.springframework.http.HttpStatus;

/**
 * Custom application runtime exception carrying an HTTP status code and
 * descriptive message.
 */
public class CustomException extends RuntimeException {

    private final HttpStatus status;

    public CustomException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public CustomException(String message, HttpStatus status, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
