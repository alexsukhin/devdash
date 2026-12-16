package com.example.devdash.model.auth;

import com.example.devdash.helper.data.TestDatabase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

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
}
