package com.example.devdash.helper.data;

import java.nio.file.Path;
import java.sql.Connection;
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
