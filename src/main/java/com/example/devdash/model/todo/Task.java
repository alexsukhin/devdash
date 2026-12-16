package com.example.devdash.model.todo;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Represents a task in the to-do system.
 *
 * Author: Alexander Sukhin
 * Version: 31/08/2025
 */
public class Task {

    private static final DateTimeFormatter STORED = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final int id;
    private final String description;
    private final String status;
    private final int priority;
    private final String dueDate;
    private final String updatedAt;

    /**
     * @param id          Task's ID
     * @param description Task's description
     * @param status      Stored name of a TaskStatus
     * @param priority    0 = low, 1 = medium, 2 = high
     * @param dueDate     ISO date, or null
     * @param updatedAt   Last update as "yyyy-MM-dd HH:mm:ss", or null
     */
    public Task(int id, String description, String status, int priority, String dueDate, String updatedAt) {
        this.id = id;
        this.description = description;
        this.status = status;
        this.priority = priority;
        this.dueDate = dueDate;
        this.updatedAt = updatedAt;
    }

    public int getId() { return id; }

    public String getDescription() { return description; }

    public String getStatus() { return status; }

    public int getPriority() { return priority; }

    /**
     * @return The due date, or null if there is none or it cannot be read
     */
    public LocalDate getDueDate() {
        if (dueDate == null || dueDate.isBlank()) return null;
        try {
            return LocalDate.parse(dueDate);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /**
     * @return When the task last changed, such as "Updated 3 hours ago", or "" if unknown
     */
    public String getFormattedUpdatedAt() {
        return formatUpdatedAt(LocalDateTime.now());
    }

    String formatUpdatedAt(LocalDateTime now) {
        if (updatedAt == null || updatedAt.isBlank()) return "";

        long seconds = Duration.between(LocalDateTime.parse(updatedAt, STORED), now).getSeconds();
        if (seconds < 60) return "Updated just now";
        if (seconds < 3600) return ago(seconds / 60, "minute");
        if (seconds < 86400) return ago(seconds / 3600, "hour");
        return ago(seconds / 86400, "day");
    }

    private static String ago(long amount, String unit) {
        return "Updated " + amount + " " + unit + (amount == 1 ? "" : "s") + " ago";
    }
}
