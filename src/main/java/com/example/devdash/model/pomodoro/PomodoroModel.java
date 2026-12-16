package com.example.devdash.model.pomodoro;

import com.example.devdash.helper.data.SqliteConnection;

import java.sql.*;

/**
 * Model for managing Pomodoro session data.
 * Handles insertion, updating, and querying of Pomodoro sessions.
 *
 * Author: Alexander Sukhin
 * Version: 20/08/2025
 */
public class PomodoroModel {

    private final Connection connection;

    public PomodoroModel() {
        this(SqliteConnection.getConnection());
    }

    PomodoroModel(Connection connection) {
        this.connection = connection;
    }

    /**
     * Records that a session has started.
     *
     * @return The new session's ID
     */
    public int startSession(int userId, String startTime) {
        String sql = "INSERT INTO PomodoroSession (userId, startTime, endTime, duration, completed) VALUES (?, ?, ?, 0, 0)";
        try (PreparedStatement pstmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setInt(1, userId);
            pstmt.setString(2, startTime);
            pstmt.setString(3, startTime);
            pstmt.executeUpdate();
            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error adding Pomodoro session", e);
        }
    }

    /**
     * Updates an existing Pomodoro session when it ends.
     *
     * @param duration Seconds the timer was actually running, without pauses
     */
    public void endSession(int sessionId, String endTime, int duration, boolean completed) {
        String sql = "UPDATE PomodoroSession SET endTime = ?, duration = ?, completed = ? WHERE id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, endTime);
            pstmt.setInt(2, duration);
            pstmt.setBoolean(3, completed);
            pstmt.setInt(4, sessionId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error ending Pomodoro session", e);
        }
    }

    /**
     * Gets total duration of sessions today for a given user.
     * Start times are already stored in local time, so only "now" is converted.
     */
    public int getTodayTotalDuration(int userId) {
        String sql = "SELECT SUM(duration) AS total_seconds " +
                "FROM PomodoroSession " +
                "WHERE userId = ? AND DATE(startTime) = DATE('now', 'localtime')";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getInt("total_seconds");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error fetching today's total duration", e);
        }
        return 0;
    }
}
