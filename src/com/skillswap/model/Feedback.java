package com.skillswap.model;

import com.skillswap.interfaces.Identifiable;

import java.time.LocalDateTime;

/**
 * Feedback Model
 * Demonstrates Encapsulation, Constructor Overloading, and evaluation tracking.
 */
public class Feedback implements Identifiable {
    private long id;
    private long exchangeRequestId;
    private Student reviewer;
    private Student reviewedStudent;
    private int teachingRating;   // 1 to 5
    private int overallRating;    // 1 to 5
    private String comment;
    private LocalDateTime createdAt;

    public Feedback(long id, long exchangeRequestId, Student reviewer,
                    Student reviewedStudent, int teachingRating, int overallRating, String comment) {
        this(id, exchangeRequestId, reviewer, reviewedStudent, teachingRating, overallRating, comment, LocalDateTime.now());
    }

    public Feedback(long id, long exchangeRequestId, Student reviewer,
                    Student reviewedStudent, int teachingRating, int overallRating,
                    String comment, LocalDateTime createdAt) {
        this.id = id;
        this.exchangeRequestId = exchangeRequestId;
        this.reviewer = reviewer;
        this.reviewedStudent = reviewedStudent;
        this.teachingRating = teachingRating;
        this.overallRating = overallRating;
        this.comment = comment;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public double getAverageScore() {
        return (teachingRating + overallRating) / 2.0;
    }

    @Override
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getExchangeRequestId() { return exchangeRequestId; }
    public void setExchangeRequestId(long exchangeRequestId) { this.exchangeRequestId = exchangeRequestId; }

    public Student getReviewer() { return reviewer; }
    public void setReviewer(Student reviewer) { this.reviewer = reviewer; }

    public Student getReviewedStudent() { return reviewedStudent; }
    public void setReviewedStudent(Student reviewedStudent) { this.reviewedStudent = reviewedStudent; }

    public int getTeachingRating() { return teachingRating; }
    public void setTeachingRating(int teachingRating) { this.teachingRating = teachingRating; }

    public int getOverallRating() { return overallRating; }
    public void setOverallRating(int overallRating) { this.overallRating = overallRating; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    @Override
    public String toString() {
        return String.format("Feedback[#%d] %s -> %s | Teaching: %d/5 | Overall: %d/5 | \"%s\"",
                id,
                reviewer != null ? reviewer.getName() : "?",
                reviewedStudent != null ? reviewedStudent.getName() : "?",
                teachingRating, overallRating, comment);
    }
}
