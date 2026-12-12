package com.skillswap.repository;

import com.skillswap.database.DBConnection;
import com.skillswap.exception.DatabaseException;
import com.skillswap.interfaces.CrudRepository;
import com.skillswap.model.Skill;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC Repository for the 'skills' table.
 * Demonstrates Statement, PreparedStatement, parameter binding, executeQuery, executeUpdate, and try-with-resources.
 */
public class SkillRepository implements CrudRepository<Skill, Long> {

    @Override
    public Skill save(Skill skill) throws DatabaseException {
        String sql = "INSERT INTO skills (skill_name, category) VALUES (?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, skill.getSkillName());
            ps.setString(2, skill.getCategory());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    skill.setId(keys.getLong(1));
                }
            }
            return skill;
        } catch (SQLException e) {
            throw new DatabaseException("Error saving skill '" + skill.getSkillName() + "': " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Skill> findById(Long id) throws DatabaseException {
        String sql = "SELECT id, skill_name, category FROM skills WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error finding skill by ID " + id + ": " + e.getMessage(), e);
        }
    }

    public Optional<Skill> findByName(String skillName) throws DatabaseException {
        String sql = "SELECT id, skill_name, category FROM skills WHERE LOWER(skill_name) = LOWER(?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, skillName.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error searching skill '" + skillName + "': " + e.getMessage(), e);
        }
    }

    @Override
    public List<Skill> findAll() throws DatabaseException {
        String sql = "SELECT id, skill_name, category FROM skills ORDER BY id ASC";
        List<Skill> result = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                result.add(mapRow(rs));
            }
            return result;
        } catch (SQLException e) {
            throw new DatabaseException("Error loading skills: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean update(Skill skill) throws DatabaseException {
        String sql = "UPDATE skills SET skill_name = ?, category = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, skill.getSkillName());
            ps.setString(2, skill.getCategory());
            ps.setLong(3, skill.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Error updating skill ID " + skill.getId() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public boolean deleteById(Long id) throws DatabaseException {
        String sql = "DELETE FROM skills WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Error deleting skill ID " + id + ": " + e.getMessage(), e);
        }
    }

    private Skill mapRow(ResultSet rs) throws SQLException {
        return new Skill(
                rs.getLong("id"),
                rs.getString("skill_name"),
                rs.getString("category")
        );
    }
}

