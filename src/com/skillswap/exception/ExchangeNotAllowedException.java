package com.skillswap.exception;

/**
 * Checked exception thrown when an exchange violates domain rules
 * (e.g., self-exchange, incompatible skills, or uncompleted state).
 */
public class ExchangeNotAllowedException extends Exception {
    private static final long serialVersionUID = 1L;

    public ExchangeNotAllowedException(String message) {
        super(message);
    }
}

