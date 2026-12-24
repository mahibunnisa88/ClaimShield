package com.revanth.insurance.dto;

/** One password rule for registration, reset and change. */
final class PasswordRule {

    static final String REGEX = "^(?=.*[a-z])(?=.*[A-Z])(?=.*[0-9]).{8,72}$";
    static final String MESSAGE = "Use 8 or more characters with a capital letter, a small letter and a number";

    private PasswordRule() {
    }
}
