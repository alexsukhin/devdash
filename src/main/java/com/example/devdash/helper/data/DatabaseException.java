package com.example.devdash.helper.data;

/**
 * The database cannot be used. The message is written for the user.
 */
public class DatabaseException extends RuntimeException {

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
