package com.revanth.insurance.exception;

/** Approval limit or segregation-of-duties failure. -> HTTP 403 */
public class ApprovalDeniedException extends RuntimeException {
    public ApprovalDeniedException(String message) {
        super(message);
    }
}
