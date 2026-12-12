package com.skillswap.model;

import com.skillswap.interfaces.Matchable;
import com.skillswap.interfaces.Rateable;

import java.util.ArrayList;
import java.util.List;

/**
 * Student Class
 * Demonstrates:
 * 1. Inheritance (extends User)
 * 2. Multiple Interfaces (Comparable<Student>, Rateable, Matchable)
 * 3. Constructor Overloading, this() chaining, super()
 * 4. Static Student ID generation
 */
public class Student extends User implements Comparable<Student>, Rateable, Matchable {

    private static int nextGeneratedSuffix = 501;

    private double avgRating;
    private int reviewCount;

    // Collections: lists of skills offered and wanted
    private List<Skill> teachSkills = new ArrayList<>();
    private List<Skill> learnSkills = new ArrayList<>();

    // Constructor 1: Default Constructor
    public Student() {
        super();
    }

    // Constructor 2: Registration Constructor (Overloading + super)
    public Student(String studentId, String name, String email,
                   String password, String department, int semester) {
        this(0, studentId, name, email, password, department, semester, "", 0.0, 0);
    }

    // Constructor 3: Full Constructor (Overloading + super)
    public Student(long id, String studentId, String name, String email,
                   String password, String department, int semester,
                   String description, double avgRating, int reviewCount) {
        super(id, studentId, name, email, password, department, semester, description);
        this.avgRating = avgRating;
        this.reviewCount = reviewCount;
    }

    /**
     * Generates a unique sequential Student ID (e.g., 2510990501).
     */
    public static synchronized String generateUniqueStudentId() {
        return "2510990" + (nextGeneratedSuffix++);
    }

    public static synchronized void ensureSuffixAbove(String existingStudentId) {
        if (existingStudentId != null && existingStudentId.startsWith("2510990")) {
            try {
                int suffix = Integer.parseInt(existingStudentId.substring("2510990".length()));
                if (suffix >= nextGeneratedSuffix) {
                    nextGeneratedSuffix = suffix + 1;
                }
            } catch (NumberFormatException ignored) {
                // Non-numeric suffix; keep current counter
            }
        }
    }

    @Override
    public String getRole() {
        return "STUDENT";
    }

    @Override
    public String getDashboardSummary() {
        return String.format("%s (%s | Sem %d) - Teaches %d, Learns %d | Rating: %.2f/5.0 (%d reviews)%s",
                getName(), getDepartment(), getSemester(),
                teachSkills.size(), learnSkills.size(),
                avgRating, reviewCount,
                isTopRated() ? " [TOP RATED]" : "");
    }

    public boolean isTopRated() {
        return this.avgRating >= 4.5 && this.reviewCount >= 1;
    }

    /**
     * Natural ordering: highest rating first, then alphabetical by name.
     */
    @Override
    public int compareTo(Student other) {
        int ratingCmp = Double.compare(other.avgRating, this.avgRating);
        if (ratingCmp != 0) {
            return ratingCmp;
        }
        String myName = getName() != null ? getName() : "";
        String otherName = other.getName() != null ? other.getName() : "";
        return myName.compareToIgnoreCase(otherName);
    }

    public void addTeachSkill(Skill skill) {
        if (skill != null && !teachSkills.contains(skill)) {
            teachSkills.add(skill);
        }
    }

    public void removeTeachSkill(long skillId) {
        teachSkills.removeIf(s -> s.getId() == skillId);
    }

    public void addLearnSkill(Skill skill) {
        if (skill != null && !learnSkills.contains(skill)) {
            learnSkills.add(skill);
        }
    }

    public void removeLearnSkill(long skillId) {
        learnSkills.removeIf(s -> s.getId() == skillId);
    }

    @Override
    public boolean teaches(String skillName) {
        if (skillName == null) return false;
        return teachSkills.stream().anyMatch(s -> s.getSkillName().equalsIgnoreCase(skillName.trim()));
    }

    @Override
    public boolean wantsToLearn(String skillName) {
        if (skillName == null) return false;
        return learnSkills.stream().anyMatch(s -> s.getSkillName().equalsIgnoreCase(skillName.trim()));
    }

    @Override
    public void updateRating(double averageRating, int reviewCount) {
        this.avgRating = averageRating;
        this.reviewCount = reviewCount;
    }

    @Override
    public double getAvgRating() { return avgRating; }
    public void setAvgRating(double avgRating) { this.avgRating = avgRating; }

    @Override
    public int getReviewCount() { return reviewCount; }
    public void setReviewCount(int reviewCount) { this.reviewCount = reviewCount; }

    public List<Skill> getTeachSkills() { return teachSkills; }
    public void setTeachSkills(List<Skill> teachSkills) {
        this.teachSkills = teachSkills != null ? teachSkills : new ArrayList<>();
    }

    public List<Skill> getLearnSkills() { return learnSkills; }
    public void setLearnSkills(List<Skill> learnSkills) {
        this.learnSkills = learnSkills != null ? learnSkills : new ArrayList<>();
    }
}
