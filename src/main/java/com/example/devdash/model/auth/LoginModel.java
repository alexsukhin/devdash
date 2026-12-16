package com.example.devdash.model.auth;

import com.example.devdash.helper.data.SqliteConnection;

import java.sql.*;

/**
 * Singleton model for handling user login and signup operations.
 *
 * Author: Alexander Sukhin
 * Version: 04/08/2025
 */
public class LoginModel {

    private static LoginModel instance;
    private final Connection connection;

    private LoginModel() {
        this(SqliteConnection.getConnection());
    }

    LoginModel(Connection connection) {
        this.connection = connection;
    }

    /**
     * Returns the singleton instance of LoginModel.
     *
     * @return LoginModel instance
     */
    public static LoginModel getInstance() {
        if (instance == null) {
            instance = new LoginModel();
        }
        return instance;
    }

    /**
     * Checks if the database connection is valid and open.
     *
     * @return True if connected and not closed, false otherwise
     */
    public boolean isDbConnected() {
        try {
            return connection != null && !connection.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    /**
     * Attempts to authenticate a user by username and password.
     * An account from before hashing was added is upgraded the first time it logs in.
     *
     * @param username The username provided
     * @param password The password provided
     * @return A User object if authentication succeeds, null otherwise
     * @throws SQLException If a database access error occurs
     */
    public User login(String username, String password) throws SQLException {
        if (isBlank(username) || password == null || password.isEmpty()) return null;

        String sql = "SELECT * FROM User WHERE username = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, username.trim());

            try (ResultSet resultSet = stmt.executeQuery()) {
                if (!resultSet.next()) return null;

                String stored = resultSet.getString("password");
                if (stored == null || !PasswordHasher.matches(password, stored)) return null;

                User user = new User(
                        resultSet.getString("username"),
                        resultSet.getString("accessToken"),
                        resultSet.getInt("id")
                );
                if (PasswordHasher.isLegacy(stored)) updatePassword(user.getID(), password);
                return user;
            }
        }
    }

    private void updatePassword(int userID, String password) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement("UPDATE User SET password = ? WHERE id = ?")) {
            stmt.setString(1, PasswordHasher.hash(password));
            stmt.setInt(2, userID);
            stmt.executeUpdate();
        }
    }

    /**
     * Registers a new user with default preferences.
     *
     * @param username  The username provided
     * @param firstName The first name provided
     * @param lastName  The last name provided
     * @param password  The password provided
     * @return A User object for the user, or null if input invalid
     * @throws SQLException if a database access error occurs
     */
    public User signup(String username, String firstName, String lastName, String password) throws SQLException {
        if (isBlank(username) || isBlank(firstName) || isBlank(lastName) || password == null || password.isEmpty()) {
            return null;
        }

        String sql = "INSERT INTO User (username, firstName, lastName, password) VALUES (?, ?, ?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, username.trim());
            stmt.setString(2, firstName.trim());
            stmt.setString(3, lastName.trim());
            stmt.setString(4, PasswordHasher.hash(password));
            stmt.executeUpdate();

            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (!generatedKeys.next()) throw new SQLException("Creating user failed, no ID obtained.");
                int id = generatedKeys.getInt(1);
                createPreferences(id);
                return new User(username.trim(), null, id);
            }
        }
    }

    private void createPreferences(int userID) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement("INSERT INTO UserPreferences (userId) VALUES (?)")) {
            stmt.setInt(1, userID);
            stmt.executeUpdate();
        }
    }

    /**
     * Retrieves the username for a given user.
     *
     * @param userID The user's id
     * @return The user's username, or null if there is no such user
     */
    public String getUsername(int userID) {
        try (PreparedStatement stmt = connection.prepareStatement("SELECT username FROM User WHERE id = ?")) {
            stmt.setInt(1, userID);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getString("username");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Checks if a username already exists in the database.
     *
     * @param username Username to check
     * @return True if username exists, false otherwise
     * @throws SQLException If a database access error occurs
     */
    public boolean doesUserExist(String username) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement("SELECT 1 FROM User WHERE username = ?")) {
            stmt.setString(1, username.trim());
            try (ResultSet resultSet = stmt.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    /**
     * Stores the user's GitHub access token.
     *
     * @param accessToken GitHub personal access token, or null to unlink
     * @param userID      User's id
     */
    public void setGitHubAccessToken(String accessToken, int userID) {
        try (PreparedStatement stmt = connection.prepareStatement("UPDATE User SET accessToken = ? WHERE id = ?")) {
            stmt.setString(1, accessToken);
            stmt.setInt(2, userID);
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
