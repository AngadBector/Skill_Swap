package com.skillswap.interfaces;

/**
 * Contract for entities that accumulate peer review ratings.
 */
public interface Rateable {
    double getAvgRating();
    int getReviewCount();
    void updateRating(double averageRating, int reviewCount);
}

