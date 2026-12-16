package com.example.devdash.model.auth;

import com.example.devdash.helper.data.SqliteConnection;

import java.sql.*;

/**
 * Reads and writes each user's preferences.
 *
 * Author: Alexander Sukhin
 * Version: 20/08/2025
 */
public class PreferencesModel {
    private static PreferencesModel instance;
    private final Connection connection;

    private PreferencesModel() {
        this(SqliteConnection.getConnection());
    }

    PreferencesModel(Connection connection) {
        this.connection = connection;
    }

    /**
     * Singleton accessor
     */
    public static PreferencesModel getInstance() {
        if (instance == null) {
            instance = new PreferencesModel();
        }
        return instance;
    }

    public boolean getDarkMode(int userId) { return read("darkMode", userId, 0) != 0; }

    public void updateDarkMode(int userId, boolean darkMode) { write("darkMode", userId, darkMode ? 1 : 0); }

    /**
     * @return True if there are accounts and all of them use the dark theme, so the login page can match
     */
    public boolean isDarkForEveryone() {
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT MIN(COALESCE(darkMode, 0)) FROM UserPreferences")) {
            return rs.next() && rs.getInt(1) != 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /** @return Focus length in minutes */
    public int getFocusTime(int userId) { return read("focusTime", userId, 25); }

    public void updateFocusTime(int userId, int minutes) { write("focusTime", userId, minutes); }

    /** @return Break length in minutes */
    public int getBreakTime(int userId) { return read("breakTime", userId, 5); }

    public void updateBreakTime(int userId, int minutes) { write("breakTime", userId, minutes); }

    /** @return Number of words in a typing test */
    public int getTestLength(int userId) { return read("testLength", userId, 10); }

    public void updateTestLength(int userId, int words) { write("testLength", userId, words); }

    public boolean getPunctuation(int userId) { return read("punctuation", userId, 0) != 0; }

    public void updatePunctuation(int userId, boolean punctuation) { write("punctuation", userId, punctuation ? 1 : 0); }

    // Column names only ever come from the methods above, never from user input.
    private int read(String column, int userId, int fallback) {
        String sql = "SELECT " + column + " FROM UserPreferences WHERE userId = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    int value = rs.getInt(1);
                    if (!rs.wasNull()) return value;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return fallback;
    }

    private void write(String column, int userId, int value) {
        String sql = "UPDATE UserPreferences SET " + column + " = ? WHERE userId = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, value);
            stmt.setInt(2, userId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
