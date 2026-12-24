package com.revanth.insurance.exception;

import java.util.List;

/** A claim broke one or more business rules. -> HTTP 422 */
public class BusinessRuleException extends RuntimeException {

    private final List<String> violations;

    public BusinessRuleException(List<String> violations) {
        super("Claim rule violation: " + String.join("; ", violations));
        this.violations = violations;
    }

    public List<String> getViolations() {
        return violations;
    }
}
