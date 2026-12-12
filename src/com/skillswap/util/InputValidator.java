package com.skillswap.util;

import com.skillswap.exception.InvalidInputException;

/**
 * Utility class for console & CSV input validation.
 * Demonstrates Wrapper classes (Integer, Double, Boolean), autoboxing/unboxing,
 * String validation, and unchecked custom exception (InvalidInputException).
 */
public final class InputValidator {

    private InputValidator() {
    }

    public static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new InvalidInputException(fieldName + " cannot be blank.");
        }
        return value.trim();
    }

    public static String validateEmail(String email) {
        String clean = requireNonBlank(email, "Email");
        int atIndex = clean.indexOf('@');
        int dotIndex = clean.lastIndexOf('.');
        if (atIndex <= 0 || dotIndex <= atIndex + 1 || dotIndex >= clean.length() - 1) {
            throw new InvalidInputException("Invalid email format: " + clean);
        }
        return clean;
    }

    public static String validatePassword(String password) {
        if (password == null || password.trim().length() < 6) {
            throw new InvalidInputException("Password must be at least 6 characters long.");
        }
        return password.trim();
    }

    public static int parseBoundedInt(String raw, String fieldName, int min, int max) {
        String clean = requireNonBlank(raw, fieldName);
        try {
            // Explicit use of Integer wrapper class and unboxing
            Integer parsed = Integer.valueOf(clean);
            int value = parsed;
            if (value < min || value > max) {
                throw new InvalidInputException(
                        String.format("%s must be between %d and %d (received %d).", fieldName, min, max, value));
            }
            return value;
        } catch (NumberFormatException e) {
            throw new InvalidInputException(fieldName + " must be a valid integer.");
        }
    }

    public static long parsePositiveLong(String raw, String fieldName) {
        String clean = requireNonBlank(raw, fieldName);
        try {
            Long parsed = Long.valueOf(clean);
            long value = parsed;
            if (value <= 0) {
                throw new InvalidInputException(fieldName + " must be a positive number.");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new InvalidInputException(fieldName + " must be a valid number.");
        }
    }

    public static double parseRatingThreshold(String raw) {
        String clean = requireNonBlank(raw, "Rating threshold");
        try {
            Double val = Double.valueOf(clean);
            double d = val;
            if (d < 0.0 || d > 5.0) {
                throw new InvalidInputException("Rating threshold must be between 0.0 and 5.0.");
            }
            return d;
        } catch (NumberFormatException e) {
            throw new InvalidInputException("Rating threshold must be a decimal number.");
        }
    }
}

