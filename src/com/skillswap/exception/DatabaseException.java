package com.skillswap.exception;

/**
 * Checked exception wrapping JDBC and MySQL persistence errors.
 */
public class DatabaseException extends Exception {
    public DatabaseException(String message) {
        super(message);
    }

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}

