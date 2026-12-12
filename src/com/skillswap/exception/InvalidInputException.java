package com.skillswap.exception;

/**
 * Unchecked custom exception thrown when user input fails validation rules.
 */
public class InvalidInputException extends RuntimeException {
    public InvalidInputException(String message) {
        super(message);
    }
}

