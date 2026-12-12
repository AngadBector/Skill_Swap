package com.skillswap.repository;

import com.skillswap.database.DBConnection;
import com.skillswap.exception.DatabaseException;
import com.skillswap.interfaces.CrudRepository;
import com.skillswap.model.Skill;
import com.skillswap.model.Student;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC Repository for 'students' and 'student_skills' tables.
 * Keeps SQL persistence completely separate from business logic.
 */
public class StudentRepository implements CrudRepository<Student, Long> {

    @Override
    public Student save(Student student) throws DatabaseException {
        String sql = "INSERT INTO students (student_id, name, email, password, department, semester, description, avg_rating, review_count) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, student.getStudentId());
            ps.setString(2, student.getName());
            ps.setString(3, student.getEmail());
            ps.setString(4, student.getPassword());
            ps.setString(5, student.getDepartment());
            ps.setInt(6, student.getSemester());
            ps.setString(7, student.getDescription());
            ps.setDouble(8, student.getAvgRating());
            ps.setInt(9, student.getReviewCount());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    student.setId(keys.getLong(1));
                }
            }
            return student;
        } catch (SQLException e) {
            throw new DatabaseException("Error saving student '" + student.getStudentId() + "': " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Student> findById(Long id) throws DatabaseException {
        String sql = "SELECT * FROM students WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Student s = mapRow(rs);
                    loadSkillsForStudent(conn, s);
                    return Optional.of(s);
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error finding student ID " + id + ": " + e.getMessage(), e);
        }
    }

    public Optional<Student> findByStudentId(String studentId) throws DatabaseException {
        String sql = "SELECT * FROM students WHERE LOWER(student_id) = LOWER(?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, studentId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Student s = mapRow(rs);
                    loadSkillsForStudent(conn, s);
                    return Optional.of(s);
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error finding student by student_id '" + studentId + "': " + e.getMessage(), e);
        }
    }

    @Override
    public List<Student> findAll() throws DatabaseException {
        String sql = "SELECT * FROM students ORDER BY id ASC";
        List<Student> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Student s = mapRow(rs);
                loadSkillsForStudent(conn, s);
                list.add(s);
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Error loading all students: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean update(Student student) throws DatabaseException {
        String sql = "UPDATE students SET name = ?, email = ?, department = ?, semester = ?, " +
                     "description = ?, avg_rating = ?, review_count = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, student.getName());
            ps.setString(2, student.getEmail());
            ps.setString(3, student.getDepartment());
            ps.setInt(4, student.getSemester());
            ps.setString(5, student.getDescription());
            ps.setDouble(6, student.getAvgRating());
            ps.setInt(7, student.getReviewCount());
            ps.setLong(8, student.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Error updating student ID " + student.getId() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public boolean deleteById(Long id) throws DatabaseException {
        String sql = "DELETE FROM students WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Error deleting student ID " + id + ": " + e.getMessage(), e);
        }
    }

    public boolean deleteByStudentId(String studentId) throws DatabaseException {
        String sql = "DELETE FROM students WHERE LOWER(student_id) = LOWER(?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, studentId.trim());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Error deleting student '" + studentId + "': " + e.getMessage(), e);
        }
    }

    public void addStudentSkill(long studentDbId, long skillId, String skillType) throws DatabaseException {
        String sql = "INSERT IGNORE INTO student_skills (student_db_id, skill_id, skill_type) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, studentDbId);
            ps.setLong(2, skillId);
            ps.setString(3, skillType);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Error linking student skill: " + e.getMessage(), e);
        }
    }

    public void removeStudentSkill(long studentDbId, long skillId, String skillType) throws DatabaseException {
        String sql = "DELETE FROM student_skills WHERE student_db_id = ? AND skill_id = ? AND skill_type = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, studentDbId);
            ps.setLong(2, skillId);
            ps.setString(3, skillType);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Error removing student skill: " + e.getMessage(), e);
        }
    }

    public int countStudents() throws DatabaseException {
        String sql = "SELECT COUNT(*) AS total FROM students";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            if (rs.next()) {
                return rs.getInt("total");
            }
            return 0;
        } catch (SQLException e) {
            throw new DatabaseException("Error counting students: " + e.getMessage(), e);
        }
    }

    private void loadSkillsForStudent(Connection conn, Student s) throws SQLException {
        String sql = "SELECT sk.id, sk.skill_name, sk.category, ss.skill_type " +
                     "FROM student_skills ss " +
                     "JOIN skills sk ON ss.skill_id = sk.id " +
                     "WHERE ss.student_db_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, s.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Skill skill = new Skill(
                            rs.getLong("id"),
                            rs.getString("skill_name"),
                            rs.getString("category")
                    );
                    String type = rs.getString("skill_type");
                    if ("TEACH".equalsIgnoreCase(type)) {
                        s.addTeachSkill(skill);
                    } else if ("LEARN".equalsIgnoreCase(type)) {
                        s.addLearnSkill(skill);
                    }
                }
            }
        }
    }

    private Student mapRow(ResultSet rs) throws SQLException {
        return new Student(
                rs.getLong("id"),
                rs.getString("student_id"),
                rs.getString("name"),
                rs.getString("email"),
                rs.getString("password"),
                rs.getString("department"),
                rs.getInt("semester"),
                rs.getString("description"),
                rs.getDouble("avg_rating"),
                rs.getInt("review_count")
        );
    }
}

