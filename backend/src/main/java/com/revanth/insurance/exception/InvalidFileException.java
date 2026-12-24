package com.revanth.insurance.exception;

import org.springframework.http.HttpStatus;

/** Bad upload. Status is 415 for a wrong file type, 400 for empty/too large. */
public class InvalidFileException extends RuntimeException {

    private final HttpStatus status;

    public InvalidFileException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
