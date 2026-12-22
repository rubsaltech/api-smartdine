package com.rubsaltech.smartdine.common.exception;

/**
 * Thrown for state-machine violations, duplicate submissions and other
 * "the request is well-formed but the current state forbids it" cases.
 */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
