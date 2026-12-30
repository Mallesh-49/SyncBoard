package com.collabspace.common.exception;

/**
 * Thrown when an operation conflicts with existing state (e.g., duplicate email or membership).
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
