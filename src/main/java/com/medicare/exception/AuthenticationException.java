package com.medicare.exception;

/**
 * Thrown when login credentials fail, an account is deactivated,
 * or a user attempts an unauthorized role/record operation.
 */
public class AuthenticationException extends MedicareException {

    private static final long serialVersionUID = 1L;

    public AuthenticationException(String message) {
        super(message);
    }

    public AuthenticationException(String message, Throwable cause) {
        super(message, cause);
    }
}
