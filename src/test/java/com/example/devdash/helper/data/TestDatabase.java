package com.example.devdash.helper.data;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** A new database file with one account (id 1) in it. */
public final class TestDatabase {

    private TestDatabase() {
    }

    public static Connection create(Path folder) throws Exception {
        Connection connection = SqliteConnection.open(folder.resolve("new folder").resolve("test.db"));
        run(connection, "INSERT INTO User (username, firstName, lastName, password) VALUES ('sam', 'Sam', 'Lee', 'old password')");
        run(connection, "INSERT INTO UserPreferences (userId) VALUES (1)");
        return connection;
    }

    /**
     * A file as the first version left it, with account 1 and some work in it. The repository never held the
     * original CREATE statements, so these tables have the names and columns that version's queries used,
     * and as few rules as possible.
     */
    public static void createOldVersion(Path file) throws SQLException {
        try (Connection old = DriverManager.getConnection("jdbc:sqlite:" + file)) {
            run(old, "CREATE TABLE User (id INTEGER PRIMARY KEY, username TEXT, firstName TEXT, lastName TEXT, password TEXT, accessToken TEXT, typingStreak INTEGER)");
            run(old, "CREATE TABLE UserPreferences (userId INTEGER, darkMode INTEGER, focusTime INTEGER, breakTime INTEGER, testLength INTEGER, punctuation INTEGER)");
            run(old, "CREATE TABLE Sprint (id INTEGER PRIMARY KEY, userId INTEGER, name TEXT, startDate TEXT, endDate TEXT)");
            run(old, "CREATE TABLE Task (id INTEGER PRIMARY KEY, userId INTEGER, sprintId INTEGER, description TEXT, status TEXT, priority INTEGER, dueDate TEXT, updatedAt TEXT)");
            run(old, "CREATE TABLE PomodoroSession (id INTEGER PRIMARY KEY, userId INTEGER, startTime TEXT, endTime TEXT, duration INTEGER, completed INTEGER)");
            run(old, "CREATE TABLE TypingSession (id INTEGER PRIMARY KEY, userId INTEGER, testLength INTEGER, punctuation INTEGER, startTime TEXT, endTime TEXT, wpm REAL, accuracy REAL)");
            run(old, "INSERT INTO User VALUES (1, 'sam', 'Sam', 'Lee', 'plain-old-password', 'made-up-old-token', 3)");
            run(old, "INSERT INTO Sprint VALUES (1, 1, 'Old sprint', '2025-08-01', '2025-08-14')");
            run(old, "INSERT INTO Task VALUES (1, 1, 1, 'Old task', 'TODO', 1, '2025-08-10', NULL)");
        }
    }

    public static void run(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    public static String read(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement(); ResultSet row = statement.executeQuery(sql)) {
            return row.next() ? row.getString(1) : null;
        }
    }
}
