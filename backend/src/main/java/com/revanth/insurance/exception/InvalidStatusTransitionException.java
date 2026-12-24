package com.revanth.insurance.exception;

/** -> HTTP 409 */
public class InvalidStatusTransitionException extends RuntimeException {
    public InvalidStatusTransitionException(String message) {
        super(message);
    }
}
