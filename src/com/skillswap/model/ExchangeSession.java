package com.skillswap.model;

import com.skillswap.enums.SessionStatus;
import com.skillswap.interfaces.Identifiable;

import java.time.LocalDateTime;

/**
 * Exchange Session Model
 * Created after an ExchangeRequest is ACCEPTED to schedule and track the live mentoring session.
 */
public class ExchangeSession implements Identifiable {

    private long id;
    private long exchangeRequestId;
    private Student mentor;
    private Student learner;
    private Skill skillTaught;
    private String topic;
    private String scheduledTime;
    private int durationMinutes;
    private String meetingMode;
    private String notes;
    private SessionStatus status;
    private LocalDateTime createdAt;

    public ExchangeSession(long id, long exchangeRequestId, Student mentor, Student learner,
                           Skill skillTaught, String topic, String scheduledTime) {
        this(id, exchangeRequestId, mentor, learner, skillTaught, topic, scheduledTime,
                60, "Campus Study Room / Online", "");
    }

    public ExchangeSession(long id, long exchangeRequestId, Student mentor, Student learner,
                           Skill skillTaught, String topic, String scheduledTime,
                           int durationMinutes, String meetingMode, String notes) {
        this.id = id;
        this.exchangeRequestId = exchangeRequestId;
        this.mentor = mentor;
        this.learner = learner;
        this.skillTaught = skillTaught;
        this.topic = topic;
        this.scheduledTime = scheduledTime;
        this.durationMinutes = durationMinutes;
        this.meetingMode = meetingMode;
        this.notes = notes;
        this.status = SessionStatus.SCHEDULED;
        this.createdAt = LocalDateTime.now();
    }

    @Override
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getExchangeRequestId() { return exchangeRequestId; }
    public void setExchangeRequestId(long exchangeRequestId) { this.exchangeRequestId = exchangeRequestId; }

    public Student getMentor() { return mentor; }
    public void setMentor(Student mentor) { this.mentor = mentor; }

    public Student getLearner() { return learner; }
    public void setLearner(Student learner) { this.learner = learner; }

    public Skill getSkillTaught() { return skillTaught; }
    public void setSkillTaught(Skill skillTaught) { this.skillTaught = skillTaught; }

    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }

    public String getScheduledTime() { return scheduledTime; }
    public void setScheduledTime(String scheduledTime) { this.scheduledTime = scheduledTime; }

    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }

    public String getMeetingMode() { return meetingMode; }
    public void setMeetingMode(String meetingMode) { this.meetingMode = meetingMode; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public SessionStatus getStatus() { return status; }
    public void setStatus(SessionStatus status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    @Override
    public String toString() {
        return String.format("Session[#%d | Req #%d] %s <-> %s | Skill: %s | Topic: %s | Time: %s (%d mins) | Mode: %s | Status: %s",
                id, exchangeRequestId,
                mentor != null ? mentor.getName() : "?",
                learner != null ? learner.getName() : "?",
                skillTaught != null ? skillTaught.getSkillName() : "?",
                topic, scheduledTime, durationMinutes, meetingMode, status);
    }
}

