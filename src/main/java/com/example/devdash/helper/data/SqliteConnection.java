package com.example.devdash.helper.data;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Opens the local SQLite database, creating the file and its tables on first run.
 * A database from an older version is backed up beside the original before anything in it changes.
 *
 * Author: Alexander Sukhin
 */
public class SqliteConnection {

    /** Stored in the file as user_version. The first version of the app left it at 0. */
    static final int VERSION = 1;

    /** Reads every column the app uses, so a table without one of them is noticed straight away. */
    private static final String[] CHECKS = {
            "SELECT id, username, firstName, lastName, password, accessToken, typingStreak FROM User LIMIT 0",
            "SELECT userId, darkMode, focusTime, breakTime, testLength, punctuation FROM UserPreferences LIMIT 0",
            "SELECT id, userId, name, startDate, endDate FROM Sprint LIMIT 0",
            "SELECT id, userId, sprintId, description, status, priority, dueDate, updatedAt FROM Task LIMIT 0",
            "SELECT id, userId, startTime, endTime, duration, completed FROM PomodoroSession LIMIT 0",
            "SELECT id, userId, testLength, punctuation, startTime, endTime, wpm, accuracy FROM TypingSession LIMIT 0"
    };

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
     * @throws DatabaseException If it cannot be opened, backed up or updated
     */
    public static synchronized Connection getConnection() {
        if (connection == null) connection = open(databasePath());
        return connection;
    }

    /**
     * Opens a database file, creating or updating its tables if needed.
     *
     * @param file Path of the database file
     * @return An open connection
     * @throws DatabaseException If it cannot be opened, backed up or updated
     */
    public static Connection open(Path file) {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss"));
        String name = file.getFileName().toString().replaceFirst("[.]db$", "");
        return open(file, file.resolveSibling(name + "-backup-" + time + ".db"));
    }

    static Connection open(Path file, Path backup) {
        Connection opened = null;
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            opened = DriverManager.getConnection("jdbc:sqlite:" + file.toAbsolutePath());
            try (Statement statement = opened.createStatement()) {
                // Overwrites deleted data, so a replaced password or token does not stay readable in the file
                statement.execute("PRAGMA secure_delete = ON");
            }

            int version = readInt(opened, "PRAGMA user_version");
            if (version > VERSION) {
                throw new DatabaseException("This database was made by a newer version of DevDash, so it was left alone:\n" + file, null);
            }
            if (version < VERSION) {
                if (readInt(opened, "SELECT COUNT(*) FROM sqlite_master") > 0) backUp(opened, backup);
                update(opened);
            }
            return opened;
        } catch (SQLException | IOException e) {
            closeQuietly(opened);
            throw new DatabaseException("DevDash could not open its database:\n" + file + "\n\n" + e.getMessage(), e);
        } catch (DatabaseException e) {
            closeQuietly(opened);
            throw e;
        }
    }

    /**
     * Copies the database and checks the copy. Nothing in the original is changed.
     */
    private static void backUp(Connection database, Path backup) {
        try {
            try (PreparedStatement copy = database.prepareStatement("VACUUM INTO ?")) {
                copy.setString(1, backup.toAbsolutePath().toString());
                copy.execute();
            }
            try (Connection copy = DriverManager.getConnection("jdbc:sqlite:" + backup.toAbsolutePath());
                 Statement statement = database.createStatement();
                 ResultSet tables = statement.executeQuery("SELECT name FROM sqlite_master WHERE type = 'table'")) {
                while (tables.next()) {
                    String count = "SELECT COUNT(*) FROM \"" + tables.getString(1).replace("\"", "\"\"") + "\"";
                    if (readInt(copy, count) != readInt(database, count)) throw new SQLException("The copy is incomplete.");
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("This database is from an older version of DevDash and needs a small update. "
                    + "A backup could not be saved first, so nothing was changed.\n\nBackup file: " + backup
                    + "\n" + e.getMessage(), e);
        }
    }

    /**
     * Adds whatever is missing, all or nothing.
     */
    private static void update(Connection database) throws SQLException {
        database.setAutoCommit(false);
        try (Statement statement = database.createStatement()) {
            for (String table : SCHEMA) statement.execute(table);
            for (String check : CHECKS) statement.executeQuery(check).close();
            statement.execute("INSERT INTO UserPreferences (userId) SELECT id FROM User "
                    + "WHERE id NOT IN (SELECT userId FROM UserPreferences WHERE userId IS NOT NULL)");
            statement.execute("PRAGMA user_version = " + VERSION);
            database.commit();
        } catch (SQLException e) {
            database.rollback();
            throw e;
        }
        database.setAutoCommit(true);
    }

    private static int readInt(Connection database, String sql) throws SQLException {
        try (Statement statement = database.createStatement(); ResultSet row = statement.executeQuery(sql)) {
            return row.next() ? row.getInt(1) : 0;
        }
    }

    private static void closeQuietly(Connection database) {
        try {
            if (database != null) database.close();
        } catch (SQLException e) {
            System.err.println("Could not close the database: " + e.getMessage());
        }
    }

    /**
     * Closes the shared connection when the application stops.
     */
    public static synchronized void close() {
        closeQuietly(connection);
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
