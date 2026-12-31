package com.medicare.exception;

/**
 * Wraps SQL/JDBC persistence errors cleanly without leaking raw SQL internals to the GUI.
 */
public class DatabaseOperationException extends MedicareException {

    private static final long serialVersionUID = 1L;

    public DatabaseOperationException(String message, Throwable cause) {
        super(message, cause);
    }

    public DatabaseOperationException(String message) {
        super(message);
    }
}
