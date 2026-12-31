package com.medicare.exception;

/**
 * Thrown when booking or rescheduling collides with an existing appointment
 * or falls outside a doctor's configured availability window.
 */
public class SchedulingConflictException extends MedicareException {

    private static final long serialVersionUID = 1L;

    public SchedulingConflictException(String message) {
        super(message);
    }
}
