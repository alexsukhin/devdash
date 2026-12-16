package com.example.devdash.controller.cards.github;

import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;
import javafx.util.Duration;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;
import java.util.Map;

/**
 * Draws a year of commits, one column per week and one row per weekday from Sunday.
 *
 * Author: Alexander Sukhin
 * Version: 04/08/2025
 */
public class CommitHeatmap {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMMM yyyy");

    private final GridPane grid;

    public CommitHeatmap(GridPane grid) {
        this.grid = grid;
    }

    /**
     * @param counts Commits on each day that has any
     * @param year   Year to draw
     */
    public void show(Map<LocalDate, Integer> counts, int year) {
        grid.getChildren().clear();
        for (DayOfWeek day : new DayOfWeek[]{DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY}) {
            addLabel(day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH), 0, day.getValue() + 1, 1);
        }

        LocalDate firstDay = LocalDate.of(year, 1, 1);
        LocalDate firstSunday = firstDay.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));
        for (LocalDate day = firstDay; day.getYear() == year; day = day.plusDays(1)) {
            int week = (int) (day.toEpochDay() - firstSunday.toEpochDay()) / 7 + 1;
            if (day.getDayOfMonth() == 1) {
                addLabel(day.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH), week, 0, 4);
            }
            int count = counts.getOrDefault(day, 0);
            Region cell = new Region();
            cell.getStyleClass().addAll("heat-cell", "heat-" + level(count));
            if (day.equals(LocalDate.now())) cell.getStyleClass().add("heat-today");
            Tooltip tooltip = new Tooltip((count == 0 ? "No commits" : count == 1 ? "1 commit" : count + " commits") + " on " + day.format(DAY));
            tooltip.setShowDelay(Duration.millis(100));
            Tooltip.install(cell, tooltip);
            grid.add(cell, week, day.getDayOfWeek().getValue() % 7 + 1);
        }
    }

    private void addLabel(String text, int column, int row, int span) {
        Label label = new Label(text);
        label.getStyleClass().addAll("heat-label", "dim");
        label.setMinWidth(Region.USE_PREF_SIZE);
        grid.add(label, column, row, span, 1);
    }

    /**
     * @return Shade from 0 for none to 4 for the most
     */
    static int level(int count) {
        if (count <= 0) return 0;
        if (count <= 2) return 1;
        if (count <= 5) return 2;
        return count <= 9 ? 3 : 4;
    }
}
