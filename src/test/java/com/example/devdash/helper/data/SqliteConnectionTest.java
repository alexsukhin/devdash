package com.example.devdash.helper.data;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class SqliteConnectionTest {

    @TempDir Path folder;

    private List<Path> files() throws IOException {
        try (Stream<Path> files = Files.list(folder)) {
            return files.sorted().toList();
        }
    }

    @Test
    void firstRunCreatesTheFolderAndTablesWithoutABackup() throws Exception {
        Path file = folder.resolve("a").resolve("b").resolve("database.db");
        try (Connection first = SqliteConnection.open(file)) {
            TestDatabase.run(first, "INSERT INTO User (username, firstName, lastName, password) VALUES ('sam', 'Sam', 'Lee', 'x')");
        }
        try (Connection second = SqliteConnection.open(file); Stream<Path> files = Files.list(file.getParent())) {
            assertEquals("sam", TestDatabase.read(second, "SELECT username FROM User"));
            assertEquals("6", TestDatabase.read(second, "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%'"));
            assertEquals(1, files.count());
        }
    }

    @Test
    void oldDatabaseIsBackedUpOnceAndKeepsItsData() throws Exception {
        Path file = folder.resolve("database.db");
        TestDatabase.createOldVersion(file);

        try (Connection updated = SqliteConnection.open(file)) {
            assertEquals("Old task", TestDatabase.read(updated, "SELECT description FROM Task WHERE sprintId = 1"));
            assertEquals("1", TestDatabase.read(updated, "PRAGMA user_version"));
            assertEquals("1", TestDatabase.read(updated, "SELECT COUNT(*) FROM UserPreferences WHERE userId = 1"));
        }
        SqliteConnection.open(file).close(); // already up to date

        assertEquals(2, files().size());
        Path backup = files().stream().filter(path -> !path.equals(file)).findFirst().orElseThrow();
        assertTrue(backup.getFileName().toString().startsWith("database-backup-" + LocalDate.now().getYear() + "-"));
        try (Connection copy = DriverManager.getConnection("jdbc:sqlite:" + backup)) {
            assertEquals("0", TestDatabase.read(copy, "PRAGMA user_version"));
            assertEquals("plain-old-password", TestDatabase.read(copy, "SELECT password FROM User"));
            assertEquals("Old task", TestDatabase.read(copy, "SELECT description FROM Task"));
            assertEquals("0", TestDatabase.read(copy, "SELECT COUNT(*) FROM UserPreferences"));
        }
    }

    @Test
    void nothingChangesWhenTheBackupFails() throws Exception {
        Path file = folder.resolve("database.db");
        TestDatabase.createOldVersion(file);
        byte[] before = Files.readAllBytes(file);

        Path missingFolder = folder.resolve("missing").resolve("backup.db");
        DatabaseException problem = assertThrows(DatabaseException.class, () -> SqliteConnection.open(file, missingFolder));

        assertTrue(problem.getMessage().contains("nothing was changed"));
        assertTrue(problem.getMessage().contains(missingFolder.toString()));
        assertArrayEquals(before, Files.readAllBytes(file));
        assertEquals(List.of(file), files());
    }

    @Test
    void anUpdateThatCannotFinishIsUndone() throws Exception {
        Path file = folder.resolve("database.db");
        try (Connection other = DriverManager.getConnection("jdbc:sqlite:" + file)) {
            TestDatabase.run(other, "CREATE TABLE Task (something TEXT)");
        }
        assertThrows(DatabaseException.class, () -> SqliteConnection.open(file));
        try (Connection other = DriverManager.getConnection("jdbc:sqlite:" + file)) {
            assertEquals("1", TestDatabase.read(other, "SELECT COUNT(*) FROM sqlite_master"));
            assertEquals("0", TestDatabase.read(other, "PRAGMA user_version"));
        }
        assertEquals(2, files().size());
    }

    @Test
    void filesItDoesNotUnderstandAreLeftAlone() throws Exception {
        Path newer = folder.resolve("newer.db");
        try (Connection database = SqliteConnection.open(newer)) {
            TestDatabase.run(database, "PRAGMA user_version = 99");
        }
        byte[] before = Files.readAllBytes(newer);
        assertTrue(assertThrows(DatabaseException.class, () -> SqliteConnection.open(newer)).getMessage().contains("newer version"));
        assertArrayEquals(before, Files.readAllBytes(newer));

        Path text = Files.writeString(folder.resolve("text.db"), "This is not a database, only some text that is long enough to look at.");
        assertThrows(DatabaseException.class, () -> SqliteConnection.open(text));
        assertTrue(Files.readString(text).startsWith("This is not a database"));
    }
}
