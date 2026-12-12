package com.skillswap.enums;

/**
 * Lifecycle statuses for a skill exchange request.
 */
public enum RequestStatus {
    PENDING("Waiting for partner response"),
    ACCEPTED("Accepted - ready for exchange session"),
    REJECTED("Declined by receiver"),
    CANCELLED("Cancelled by sender"),
    COMPLETED("Exchange successfully completed");

    private final String description;

    RequestStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}

