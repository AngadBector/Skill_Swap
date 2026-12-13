package com.skillswap.util;

import com.skillswap.exception.InvalidInputException;

import java.util.regex.Pattern;

/**
 * Utility class for console & CSV input validation.
 * Demonstrates Wrapper classes (Integer, Double, Boolean), autoboxing/unboxing,
 * String validation, and unchecked custom exception (InvalidInputException).
 */
public final class InputValidator {

    /** Minimum password length accepted at registration. */
    public static final int MIN_PASSWORD_LENGTH = 8;

    /**
     * Practical email pattern: one '@', no spaces, a dotted domain and a
     * 2+ letter top-level domain (e.g. name@chitkara.edu.in).
     */
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$");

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
        if (!EMAIL_PATTERN.matcher(clean).matches() || clean.contains("..")) {
            throw new InvalidInputException("Invalid email format: " + clean);
        }
        return clean;
    }

    /**
     * Validates a new password: at least {@value #MIN_PASSWORD_LENGTH} characters,
     * containing at least one letter and one digit. Surrounding spaces are removed
     * (use {@link #normalizePassword(String)} the same way at login).
     */
    public static String validatePassword(String password) {
        String clean = normalizePassword(password);
        if (clean.length() < MIN_PASSWORD_LENGTH) {
            throw new InvalidInputException(
                    "Password must be at least " + MIN_PASSWORD_LENGTH + " characters long.");
        }
        boolean hasLetter = clean.chars().anyMatch(Character::isLetter);
        boolean hasDigit = clean.chars().anyMatch(Character::isDigit);
        if (!hasLetter || !hasDigit) {
            throw new InvalidInputException("Password must contain at least one letter and one number.");
        }
        return clean;
    }

    /**
     * Normalizes a password exactly as it is stored at registration, so login
     * compares like with like. Returns an empty string for null.
     */
    public static String normalizePassword(String password) {
        return password == null ? "" : password.trim();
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

