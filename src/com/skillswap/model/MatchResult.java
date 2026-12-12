package com.skillswap.model;

/**
 * Represents a computed skill-matching recommendation between two students.
 */
public class MatchResult {

    public enum MatchType {
        RECIPROCAL,
        PARTIAL,
        ALTERNATIVE
    }

    private final Student partner;
    private final Skill offeredSkill;
    private final Skill requestedSkill;
    private final MatchType matchType;
    private final int compatibilityScore; // 0 to 100
    private final String detail;

    public MatchResult(Student partner, Skill offeredSkill, Skill requestedSkill,
                       MatchType matchType, int compatibilityScore, String detail) {
        this.partner = partner;
        this.offeredSkill = offeredSkill;
        this.requestedSkill = requestedSkill;
        this.matchType = matchType;
        this.compatibilityScore = compatibilityScore;
        this.detail = detail;
    }

    public Student getPartner() { return partner; }
    public Student getStudent() { return partner; } // Backward-compatible accessor
    public Skill getOfferedSkill() { return offeredSkill; }
    public Skill getRequestedSkill() { return requestedSkill; }
    public MatchType getMatchType() { return matchType; }
    public int getCompatibilityScore() { return compatibilityScore; }
    public String getDetail() { return detail; }
}

