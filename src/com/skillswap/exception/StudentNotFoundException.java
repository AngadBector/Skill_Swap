package com.skillswap.exception;

/**
 * Checked exception thrown when a requested student record cannot be found.
 */
public class StudentNotFoundException extends Exception {
    public StudentNotFoundException(String message) {
        super(message);
    }
}

