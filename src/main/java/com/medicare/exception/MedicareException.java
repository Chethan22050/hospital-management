package com.medicare.exception;

/**
 * Base custom exception for the MEDICARE Healthcare Management System.
 * Demonstrates inheritance in exception hierarchy for clean error handling.
 */
public class MedicareException extends Exception {

    private static final long serialVersionUID = 1L;

    public MedicareException(String message) {
        super(message);
    }

    public MedicareException(String message, Throwable cause) {
        super(message, cause);
    }
}
