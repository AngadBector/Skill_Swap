package com.skillswap.repository;

import com.skillswap.database.DBConnection;
import com.skillswap.enums.RequestStatus;
import com.skillswap.enums.SessionStatus;
import com.skillswap.exception.DatabaseException;
import com.skillswap.model.*;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * JDBC Repository for exchange_requests, exchange_sessions, and feedback tables.
 */
public class ExchangeRepository {

    public ExchangeRequest saveRequest(ExchangeRequest req) throws DatabaseException {
        String sql = "INSERT INTO exchange_requests " +
                     "(sender_id, receiver_id, offered_skill_id, requested_skill_id, message, status, priority_level) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, req.getSender().getId());
            ps.setLong(2, req.getReceiver().getId());
            ps.setLong(3, req.getOfferedSkill().getId());
            ps.setLong(4, req.getRequestedSkill().getId());
            ps.setString(5, req.getMessage());
            ps.setString(6, req.getStatus().name());
            ps.setInt(7, req.getPriorityLevel());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    req.setId(keys.getLong(1));
                }
            }
            return req;
        } catch (SQLException e) {
            throw new DatabaseException("Error saving exchange request: " + e.getMessage(), e);
        }
    }

    public boolean updateRequestStatus(long requestId, RequestStatus status) throws DatabaseException {
        String sql = "UPDATE exchange_requests SET status = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, status.name());
            ps.setLong(2, requestId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Error updating request status for ID " + requestId + ": " + e.getMessage(), e);
        }
    }

    public List<ExchangeRequest> findAllRequests(Map<Long, Student> studentMap, Map<Long, Skill> skillMap)
            throws DatabaseException {
        String sql = "SELECT * FROM exchange_requests ORDER BY id ASC";
        List<ExchangeRequest> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Student sender = studentMap.get(rs.getLong("sender_id"));
                Student receiver = studentMap.get(rs.getLong("receiver_id"));
                Skill offered = skillMap.get(rs.getLong("offered_skill_id"));
                Skill requested = skillMap.get(rs.getLong("requested_skill_id"));
                if (sender == null || receiver == null || offered == null || requested == null) {
                    continue;
                }
                ExchangeRequest req = new ExchangeRequest(
                        rs.getLong("id"),
                        sender,
                        receiver,
                        offered,
                        requested,
                        rs.getString("message"),
                        rs.getInt("priority_level")
                );
                req.setStatus(RequestStatus.valueOf(rs.getString("status")));
                Timestamp ts = rs.getTimestamp("created_at");
                if (ts != null) req.setCreatedAt(ts.toLocalDateTime());
                list.add(req);
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Error loading exchange requests: " + e.getMessage(), e);
        }
    }

    public ExchangeSession saveSession(ExchangeSession session) throws DatabaseException {
        String sql = "INSERT INTO exchange_sessions " +
                     "(exchange_request_id, mentor_id, learner_id, skill_id, topic, scheduled_time, duration_minutes, meeting_mode, notes, status) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, session.getExchangeRequestId());
            ps.setLong(2, session.getMentor().getId());
            ps.setLong(3, session.getLearner().getId());
            ps.setLong(4, session.getSkillTaught().getId());
            ps.setString(5, session.getTopic());
            ps.setString(6, session.getScheduledTime());
            ps.setInt(7, session.getDurationMinutes());
            ps.setString(8, session.getMeetingMode());
            ps.setString(9, session.getNotes());
            ps.setString(10, session.getStatus().name());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    session.setId(keys.getLong(1));
                }
            }
            return session;
        } catch (SQLException e) {
            throw new DatabaseException("Error saving exchange session: " + e.getMessage(), e);
        }
    }

    public boolean updateSession(ExchangeSession session) throws DatabaseException {
        String sql = "UPDATE exchange_sessions SET topic = ?, scheduled_time = ?, duration_minutes = ?, " +
                     "meeting_mode = ?, notes = ?, status = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, session.getTopic());
            ps.setString(2, session.getScheduledTime());
            ps.setInt(3, session.getDurationMinutes());
            ps.setString(4, session.getMeetingMode());
            ps.setString(5, session.getNotes());
            ps.setString(6, session.getStatus().name());
            ps.setLong(7, session.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Error updating exchange session ID " + session.getId() + ": " + e.getMessage(), e);
        }
    }

    public List<ExchangeSession> findAllSessions(Map<Long, Student> studentMap, Map<Long, Skill> skillMap)
            throws DatabaseException {
        String sql = "SELECT * FROM exchange_sessions ORDER BY id ASC";
        List<ExchangeSession> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Student mentor = studentMap.get(rs.getLong("mentor_id"));
                Student learner = studentMap.get(rs.getLong("learner_id"));
                Skill skill = skillMap.get(rs.getLong("skill_id"));
                if (mentor == null || learner == null || skill == null) continue;

                ExchangeSession s = new ExchangeSession(
                        rs.getLong("id"),
                        rs.getLong("exchange_request_id"),
                        mentor,
                        learner,
                        skill,
                        rs.getString("topic"),
                        rs.getString("scheduled_time"),
                        rs.getInt("duration_minutes"),
                        rs.getString("meeting_mode"),
                        rs.getString("notes")
                );
                s.setStatus(SessionStatus.valueOf(rs.getString("status")));
                Timestamp ts = rs.getTimestamp("created_at");
                if (ts != null) s.setCreatedAt(ts.toLocalDateTime());
                list.add(s);
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Error loading exchange sessions: " + e.getMessage(), e);
        }
    }

    public Feedback saveFeedback(Feedback fb) throws DatabaseException {
        String sql = "INSERT INTO feedback " +
                     "(exchange_request_id, reviewer_id, reviewed_student_id, teaching_rating, overall_rating, comment) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, fb.getExchangeRequestId());
            ps.setLong(2, fb.getReviewer().getId());
            ps.setLong(3, fb.getReviewedStudent().getId());
            ps.setInt(4, fb.getTeachingRating());
            ps.setInt(5, fb.getOverallRating());
            ps.setString(6, fb.getComment());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    fb.setId(keys.getLong(1));
                }
            }
            return fb;
        } catch (SQLException e) {
            throw new DatabaseException("Error saving feedback: " + e.getMessage(), e);
        }
    }

    public List<Feedback> findAllFeedback(Map<Long, Student> studentMap) throws DatabaseException {
        String sql = "SELECT * FROM feedback ORDER BY id ASC";
        List<Feedback> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Student reviewer = studentMap.get(rs.getLong("reviewer_id"));
                Student reviewed = studentMap.get(rs.getLong("reviewed_student_id"));
                if (reviewer == null || reviewed == null) continue;

                Timestamp ts = rs.getTimestamp("created_at");
                Feedback fb = new Feedback(
                        rs.getLong("id"),
                        rs.getLong("exchange_request_id"),
                        reviewer,
                        reviewed,
                        rs.getInt("teaching_rating"),
                        rs.getInt("overall_rating"),
                        rs.getString("comment"),
                        ts != null ? ts.toLocalDateTime() : null
                );
                list.add(fb);
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Error loading feedback: " + e.getMessage(), e);
        }
    }
}

