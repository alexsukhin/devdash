package com.example.devdash.model.todo;

/**
 * Columns of the task board, in order. The names are what the database stores.
 */
public enum TaskStatus {
    BACKLOG("Backlog"),
    TODO("To do"),
    IN_PROGRESS("In progress"),
    DONE("Done");

    private final String label;

    TaskStatus(String label) {
        this.label = label;
    }

    /**
     * @param name Stored name
     * @return The matching status, or BACKLOG if it is missing or unknown
     */
    public static TaskStatus of(String name) {
        for (TaskStatus status : values()) if (status.name().equals(name)) return status;
        return BACKLOG;
    }

    @Override
    public String toString() {
        return label;
    }
}
