package com.skillswap.enums;

/**
 * Lifecycle statuses for a scheduled skill exchange session.
 */
public enum SessionStatus {
    SCHEDULED("Session scheduled"),
    IN_PROGRESS("Session currently in progress"),
    COMPLETED("Session completed"),
    CANCELLED("Session cancelled");

    private final String description;

    SessionStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}

