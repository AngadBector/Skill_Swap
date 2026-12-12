package com.skillswap.model;

import com.skillswap.enums.RequestStatus;
import com.skillswap.interfaces.Identifiable;

import java.time.LocalDateTime;

/**
 * Exchange Request Model
 * Demonstrates Encapsulation, Enums, Object Composition, and Comparable for PriorityQueue.
 */
public class ExchangeRequest implements Identifiable, Comparable<ExchangeRequest> {

    private long id;
    private Student sender;
    private Student receiver;
    private Skill offeredSkill;
    private Skill requestedSkill;
    private String message;
    private RequestStatus status;
    private int priorityLevel; // Higher = more urgent/reciprocal (e.g., 2 = Reciprocal, 1 = Standard)
    private LocalDateTime createdAt;

    public ExchangeRequest(long id, Student sender, Student receiver,
                           Skill offeredSkill, Skill requestedSkill, String message) {
        this(id, sender, receiver, offeredSkill, requestedSkill, message, 1);
    }

    public ExchangeRequest(long id, Student sender, Student receiver,
                           Skill offeredSkill, Skill requestedSkill, String message, int priorityLevel) {
        this.id = id;
        this.sender = sender;
        this.receiver = receiver;
        this.offeredSkill = offeredSkill;
        this.requestedSkill = requestedSkill;
        this.message = message;
        this.status = RequestStatus.PENDING;
        this.priorityLevel = priorityLevel;
        this.createdAt = LocalDateTime.now();
    }

    /**
     * Priority ordering for PriorityQueue:
     * 1. Higher priorityLevel first
     * 2. Higher sender rating first
     * 3. Earlier creation timestamp first
     */
    @Override
    public int compareTo(ExchangeRequest other) {
        int priorityCmp = Integer.compare(other.priorityLevel, this.priorityLevel);
        if (priorityCmp != 0) return priorityCmp;

        double myRating = sender != null ? sender.getAvgRating() : 0.0;
        double otherRating = other.sender != null ? other.sender.getAvgRating() : 0.0;
        int ratingCmp = Double.compare(otherRating, myRating);
        if (ratingCmp != 0) return ratingCmp;

        return this.createdAt.compareTo(other.createdAt);
    }

    @Override
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public Student getSender() { return sender; }
    public void setSender(Student sender) { this.sender = sender; }

    public Student getReceiver() { return receiver; }
    public void setReceiver(Student receiver) { this.receiver = receiver; }

    public Skill getOfferedSkill() { return offeredSkill; }
    public void setOfferedSkill(Skill offeredSkill) { this.offeredSkill = offeredSkill; }

    public Skill getRequestedSkill() { return requestedSkill; }
    public void setRequestedSkill(Skill requestedSkill) { this.requestedSkill = requestedSkill; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public RequestStatus getStatus() { return status; }
    public void setStatus(RequestStatus status) { this.status = status; }

    public int getPriorityLevel() { return priorityLevel; }
    public void setPriorityLevel(int priorityLevel) { this.priorityLevel = priorityLevel; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    @Override
    public String toString() {
        return String.format("Request[#%d] %s -> %s | Offer: %s | Want: %s | Status: %s | Priority: %d",
                id,
                sender != null ? sender.getName() : "?",
                receiver != null ? receiver.getName() : "?",
                offeredSkill != null ? offeredSkill.getSkillName() : "?",
                requestedSkill != null ? requestedSkill.getSkillName() : "?",
                status,
                priorityLevel);
    }
}
