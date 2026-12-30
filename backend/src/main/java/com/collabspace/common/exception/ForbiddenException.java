package com.collabspace.common.exception;

/**
 * Thrown when an authenticated user lacks permission for the requested action.
 */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
