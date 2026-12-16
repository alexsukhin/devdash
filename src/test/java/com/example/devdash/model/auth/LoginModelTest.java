package com.example.devdash.model.auth;

import com.example.devdash.helper.data.SqliteConnection;
import com.example.devdash.helper.data.TestDatabase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;

import static org.junit.jupiter.api.Assertions.*;

class LoginModelTest {

    @TempDir Path folder;
    private Connection connection;
    private LoginModel model;

    @BeforeEach
    void open() throws Exception {
        connection = TestDatabase.create(folder);
        model = new LoginModel(connection);
    }

    @AfterEach
    void close() throws Exception {
        connection.close();
    }

    @Test
    void newAccountCanLogInAndItsPasswordIsNotStored() throws Exception {
        User created = model.signup(" ada ", "Ada", "King", " spaced secret ");
        assertEquals("ada", created.getUsername());

        String stored = TestDatabase.read(connection, "SELECT password FROM User WHERE username = 'ada'");
        assertTrue(stored.startsWith("pbkdf2$"));
        assertFalse(stored.contains("secret"));

        assertEquals(created.getID(), model.login("ada", " spaced secret ").getID());
        assertNull(model.login("ada", "spaced secret"));
        assertNull(model.login("nobody", "spaced secret"));
        assertEquals(25, new PreferencesModel(connection).getFocusTime(created.getID()));
    }

    @Test
    void samePasswordGetsADifferentHashEachTime() {
        assertNotEquals(PasswordHasher.hash("same"), PasswordHasher.hash("same"));
    }

    @Test
    void oldPlainTextPasswordIsUpgradedOnlyByACorrectLogin() throws Exception {
        assertNull(model.login("sam", "wrong"));
        assertEquals("old password", TestDatabase.read(connection, "SELECT password FROM User WHERE id = 1"));

        assertNotNull(model.login("sam", "old password"));
        String upgraded = TestDatabase.read(connection, "SELECT password FROM User WHERE id = 1");
        assertTrue(upgraded.startsWith("pbkdf2$"));
        assertNotNull(model.login("sam", "old password"));
        assertNull(model.login("sam", upgraded), "the stored hash must not work as a password");
    }

    @Test
    void signupNeedsEveryField() throws Exception {
        assertNull(model.signup("ada", " ", "King", "secret"));
        assertFalse(model.doesUserExist("ada"));
        assertTrue(model.doesUserExist(" sam "));
    }

    @Test
    void oldDatabaseCanBeUsedAndItsSecretsAreGoneFromTheFile() throws Exception {
        Path file = folder.resolve("old.db");
        TestDatabase.createOldVersion(file);
        try (Connection old = SqliteConnection.open(file)) {
            User user = new LoginModel(old).login("sam", "plain-old-password");
            assertEquals("made-up-old-token", user.getAccessToken());
            assertEquals(25, new PreferencesModel(old).getFocusTime(user.getID()), "a blank preference falls back to the usual length");
        }
        String content = Files.readString(file, StandardCharsets.ISO_8859_1);
        assertFalse(content.contains("plain-old-password"));
        if (TokenProtection.isAvailable()) assertFalse(content.contains("made-up-old-token"));
    }

    @Test
    void tokenComesBackAfterLoggingInAgainAndCanBeRemoved() throws Exception {
        assertTrue(model.setGitHubAccessToken("made-up-token", 1));
        assertEquals("made-up-token", model.login("sam", "old password").getAccessToken());
        assertTrue(model.setGitHubAccessToken(null, 1));
        assertNull(model.login("sam", "old password").getAccessToken());
    }

    @Test
    @EnabledOnOs(OS.WINDOWS)
    void windowsProtectsTheTokenAndADamagedOneIsIgnored() throws Exception {
        model.setGitHubAccessToken("made-up-token", 1);
        String stored = TestDatabase.read(connection, "SELECT accessToken FROM User WHERE id = 1");
        assertTrue(TokenProtection.isProtected(stored));
        assertFalse(stored.contains("made-up-token"));

        TestDatabase.run(connection, "UPDATE User SET accessToken = 'dpapi:ZGFtYWdlZA==' WHERE id = 1");
        assertNull(model.login("sam", "old password").getAccessToken());
    }
}
