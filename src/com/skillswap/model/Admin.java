package com.skillswap.model;

/**
 * Admin Class
 * Demonstrates Inheritance (extends User) and Runtime Polymorphism.
 */
public class Admin extends User {

    private String accessLevel;

    public Admin() {
        super();
        this.accessLevel = "SUPER_ADMIN";
    }

    public Admin(long id, String studentId, String name, String email,
                 String password, String department) {
        this(id, studentId, name, email, password, department, "SUPER_ADMIN");
    }

    public Admin(long id, String studentId, String name, String email,
                 String password, String department, String accessLevel) {
        super(id, studentId, name, email, password, department, 0, "Platform Administrator");
        this.accessLevel = accessLevel;
    }

    @Override
    public String getRole() {
        return "ADMIN";
    }

    @Override
    public String getDashboardSummary() {
        return String.format("Admin: %s (%s) | Access Level: %s | Platform: %s",
                getName(), getEmail(), accessLevel, PLATFORM_NAME);
    }

    public String getAccessLevel() {
        return accessLevel;
    }

    public void setAccessLevel(String accessLevel) {
        this.accessLevel = accessLevel;
    }
}
