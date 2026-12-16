package com.example.devdash.helper.data;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;

import static org.junit.jupiter.api.Assertions.*;

class SqliteConnectionTest {

    @Test
    void firstRunCreatesTheFolderAndTablesAndReopeningKeepsTheData(@TempDir Path folder) throws Exception {
        Path file = folder.resolve("a").resolve("b").resolve("database.db");
        try (Connection first = SqliteConnection.open(file)) {
            TestDatabase.run(first, "INSERT INTO User (username, firstName, lastName, password) VALUES ('sam', 'Sam', 'Lee', 'x')");
        }
        assertTrue(Files.exists(file));
        try (Connection second = SqliteConnection.open(file)) {
            assertEquals("sam", TestDatabase.read(second, "SELECT username FROM User"));
            assertEquals("6", TestDatabase.read(second, "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%'"));
        }
    }
}
