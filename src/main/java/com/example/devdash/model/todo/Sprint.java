package com.example.devdash.model.todo;

import java.time.LocalDate;

/**
 * Represents a Sprint in the to-do system.
 *
 * Author: Alexander Sukhin
 * Version: 31/08/2025
 */
public class Sprint {
    private final int id;
    private final String name;
    private final LocalDate startDate;
    private final LocalDate endDate;

    /**
     * @param id        The sprint's ID, or 0 for the "No sprint" option
     * @param name      the name of the sprint
     * @param startDate the sprint start date, null for "No sprint"
     * @param endDate   the sprint end date, null for "No sprint"
     */
    public Sprint(int id, String name, LocalDate startDate, LocalDate endDate) {
        this.id = id;
        this.name = name;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    public int getId() { return id; }

    public String getName() { return name; }

    public LocalDate getStartDate() { return startDate; }

    public LocalDate getEndDate() { return endDate; }

    @Override
    public String toString() { return name; }
}
