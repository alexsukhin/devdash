package com.example.devdash.helper.data;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Opens the local SQLite database, creating the file and its tables on first run.
 *
 * Author: Alexander Sukhin
 */
public class SqliteConnection {

    private static final String[] SCHEMA = {
            """
            CREATE TABLE IF NOT EXISTS User (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT NOT NULL UNIQUE,
                firstName TEXT NOT NULL,
                lastName TEXT NOT NULL,
                password TEXT NOT NULL,
                accessToken TEXT,
                typingStreak INTEGER NOT NULL DEFAULT 0
            )""",
            """
            CREATE TABLE IF NOT EXISTS UserPreferences (
                userId INTEGER PRIMARY KEY REFERENCES User(id),
                darkMode INTEGER NOT NULL DEFAULT 0,
                focusTime INTEGER NOT NULL DEFAULT 25,
                breakTime INTEGER NOT NULL DEFAULT 5,
                testLength INTEGER NOT NULL DEFAULT 10,
                punctuation INTEGER NOT NULL DEFAULT 0
            )""",
            """
            CREATE TABLE IF NOT EXISTS Sprint (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                userId INTEGER NOT NULL REFERENCES User(id),
                name TEXT NOT NULL,
                startDate TEXT NOT NULL,
                endDate TEXT NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS Task (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                userId INTEGER NOT NULL REFERENCES User(id),
                sprintId INTEGER REFERENCES Sprint(id),
                description TEXT NOT NULL,
                status TEXT NOT NULL DEFAULT 'BACKLOG',
                priority INTEGER NOT NULL DEFAULT 0,
                dueDate TEXT,
                updatedAt TEXT DEFAULT (datetime('now', 'localtime'))
            )""",
            """
            CREATE TABLE IF NOT EXISTS PomodoroSession (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                userId INTEGER NOT NULL REFERENCES User(id),
                startTime TEXT NOT NULL,
                endTime TEXT,
                duration INTEGER NOT NULL DEFAULT 0,
                completed INTEGER NOT NULL DEFAULT 0
            )""",
            """
            CREATE TABLE IF NOT EXISTS TypingSession (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                userId INTEGER NOT NULL REFERENCES User(id),
                testLength INTEGER NOT NULL,
                punctuation INTEGER NOT NULL DEFAULT 0,
                startTime TEXT NOT NULL,
                endTime TEXT NOT NULL,
                wpm REAL NOT NULL,
                accuracy REAL NOT NULL
            )"""
    };

    private static Connection connection;

    private SqliteConnection() {
    }

    /**
     * Returns the shared connection, opening the database on first use.
     *
     * @return Connection if successful, otherwise null.
     */
    public static synchronized Connection getConnection() {
        if (connection == null) {
            try {
                connection = open(databasePath());
            } catch (SQLException | IOException e) {
                System.err.println("Could not open the database: " + e.getMessage());
            }
        }
        return connection;
    }

    /**
     * Opens a database file and makes sure every table exists.
     *
     * @param file Path of the database file
     * @return An open connection
     */
    public static Connection open(Path file) throws SQLException, IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        Connection opened = DriverManager.getConnection("jdbc:sqlite:" + file.toAbsolutePath());
        try (Statement statement = opened.createStatement()) {
            for (String table : SCHEMA) statement.execute(table);
        } catch (SQLException e) {
            opened.close();
            throw e;
        }
        return opened;
    }

    /**
     * Closes the shared connection when the application stops.
     */
    public static synchronized void close() {
        if (connection == null) return;
        try {
            connection.close();
        } catch (SQLException e) {
            System.err.println("Could not close the database: " + e.getMessage());
        }
        connection = null;
    }

    /**
     * Uses -Ddevdash.db=path when set, otherwise the usual application data folder.
     */
    static Path databasePath() {
        String override = System.getProperty("devdash.db");
        if (override != null && !override.isBlank()) return Path.of(override);

        String home = System.getProperty("user.home");
        String os = System.getProperty("os.name").toLowerCase();
        Path base;
        if (os.contains("win")) {
            String appData = System.getenv("APPDATA");
            base = appData != null ? Path.of(appData) : Path.of(home, "AppData", "Roaming");
        } else if (os.contains("mac")) {
            base = Path.of(home, "Library", "Application Support");
        } else {
            base = Path.of(home, ".local", "share");
        }
        return base.resolve("DevDash").resolve("database.db");
    }
}
