package com.example.devdash.model.github;

import java.time.LocalDateTime;

/**
 * A commit shown on the dashboard.
 *
 * @param repository  Full name of the repository
 * @param message     Full commit message
 * @param committedAt When it was committed, in local time
 *
 * Author: Alexander Sukhin
 * Version: 04/08/2025
 */
public record Commit(String repository, String message, LocalDateTime committedAt) {

    /**
     * @return The first line of the message
     */
    public String title() {
        return message.strip().lines().findFirst().orElse("No message");
    }
}
