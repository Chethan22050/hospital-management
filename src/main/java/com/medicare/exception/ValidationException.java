package com.medicare.exception;

/**
 * Thrown when user-supplied form fields or domain parameters fail validation rules.
 */
public class ValidationException extends MedicareException {

    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }
}
