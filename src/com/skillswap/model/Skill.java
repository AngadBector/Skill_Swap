package com.skillswap.model;

import com.skillswap.interfaces.Identifiable;

import java.util.Objects;

/**
 * Skill Entity
 * Demonstrates Encapsulation, Constructor Overloading, Comparable (for TreeSet),
 * and equals/hashCode overriding (for HashSet/LinkedHashSet uniqueness).
 */
public class Skill implements Identifiable, Comparable<Skill> {
    private long id;
    private String skillName;
    private String category;

    public Skill() {
        this(0, "", "General");
    }

    public Skill(String skillName) {
        this(0, skillName, "General");
    }

    public Skill(String skillName, String category) {
        this(0, skillName, category);
    }

    public Skill(long id, String skillName, String category) {
        this.id = id;
        this.skillName = skillName != null ? skillName.trim() : "";
        this.category = (category != null && !category.isBlank()) ? category.trim() : "General";
    }

    @Override
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getSkillName() { return skillName; }
    public void setSkillName(String skillName) {
        this.skillName = skillName != null ? skillName.trim() : "";
    }

    public String getCategory() { return category; }
    public void setCategory(String category) {
        this.category = (category != null && !category.isBlank()) ? category.trim() : "General";
    }

    @Override
    public int compareTo(Skill other) {
        if (other == null) return 1;
        return this.skillName.compareToIgnoreCase(other.skillName);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Skill)) return false;
        Skill skill = (Skill) o;
        return Objects.equals(skillName.toLowerCase(), skill.skillName.toLowerCase());
    }

    @Override
    public int hashCode() {
        return Objects.hash(skillName.toLowerCase());
    }

    @Override
    public String toString() {
        return skillName + " [" + category + "]";
    }
}
