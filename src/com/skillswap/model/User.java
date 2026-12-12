package com.skillswap.model;

import com.skillswap.interfaces.Identifiable;

/**
 * Abstract Base Class: User
 * Demonstrates:
 * 1. Abstraction (cannot be instantiated directly)
 * 2. Encapsulation (private fields with public getters/setters)
 * 3. Static members (PLATFORM_NAME, totalUsersCreated)
 * 4. Runtime Polymorphism (abstract getRole() and getDashboardSummary())
 */
public abstract class User implements Identifiable {

    public static final String PLATFORM_NAME = "SkillSwap";
    private static int totalUsersCreated = 0;

    private long id;
    private String studentId;
    private String name;
    private String email;
    private String password;
    private String department;
    private int semester;
    private String description;

    // Default Constructor
    public User() {
        totalUsersCreated++;
    }

    // Overloaded Minimal Constructor demonstrating 'this()' chaining
    public User(String studentId, String name, String email, String password) {
        this(0, studentId, name, email, password, "General", 1, "");
    }

    // Parameterized Constructor
    public User(long id, String studentId, String name, String email,
                String password, String department, int semester, String description) {
        this.id = id;
        this.studentId = studentId;
        this.name = name;
        this.email = email;
        this.password = password;
        this.department = department;
        this.semester = semester;
        this.description = description;
        totalUsersCreated++;
    }

    public static int getTotalUsersCreated() {
        return totalUsersCreated;
    }

    // Abstract methods demonstrating Runtime Polymorphism
    public abstract String getRole();
    public abstract String getDashboardSummary();

    @Override
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public int getSemester() { return semester; }
    public void setSemester(int semester) { this.semester = semester; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    @Override
    public String toString() {
        return String.format("[%s] ID: %s | Name: %s | Email: %s | Dept: %s",
                getRole(), studentId, name, email, department);
    }
}
