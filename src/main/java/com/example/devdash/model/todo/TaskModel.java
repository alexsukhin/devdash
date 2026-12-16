package com.example.devdash.model.todo;

import com.example.devdash.helper.data.SqliteConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads and writes tasks.
 * A task in the backlog never belongs to a sprint, whichever sprint is being shown.
 *
 * Author: Alexander Sukhin
 * Version: 31/08/2025
 */
public class TaskModel {

    private final Connection connection;

    public TaskModel() {
        this(SqliteConnection.getConnection());
    }

    TaskModel(Connection connection) {
        this.connection = connection;
    }

    /**
     * Adds a new task.
     *
     * @param priority 0 = low, 1 = medium, 2 = high
     * @param dueDate  Due date, or null
     * @param sprintID Sprint being shown; ignored for the backlog
     * @return True if insertion succeeds, false otherwise
     */
    public boolean addTask(int userID, String description, TaskStatus status, int priority, LocalDate dueDate, int sprintID) {
        return update("INSERT INTO Task (userId, description, status, priority, dueDate, sprintId, updatedAt) "
                        + "VALUES (?, ?, ?, ?, ?, ?, datetime('now','localtime'))",
                userID, description, status.name(), priority, text(dueDate), sprintFor(status, sprintID));
    }

    /**
     * Saves an edited task. The parameters are the same as for adding one.
     */
    public boolean updateTask(int id, String description, TaskStatus status, int priority, LocalDate dueDate, int sprintID) {
        return update("UPDATE Task SET description = ?, status = ?, priority = ?, dueDate = ?, sprintId = ?, "
                        + "updatedAt = datetime('now','localtime') WHERE id = ?",
                description, status.name(), priority, text(dueDate), sprintFor(status, sprintID), id);
    }

    /**
     * Moves a task to another column.
     */
    public boolean moveTask(int id, TaskStatus status, int sprintID) {
        return update("UPDATE Task SET status = ?, sprintId = ?, updatedAt = datetime('now','localtime') WHERE id = ?",
                status.name(), sprintFor(status, sprintID), id);
    }

    public boolean deleteTask(int id) {
        return update("DELETE FROM Task WHERE id = ?", id);
    }

    /**
     * @return Every task in a sprint, most important first
     */
    public List<Task> getTasksForSprint(int sprintID) {
        return query("SELECT * FROM Task WHERE sprintId = ? ORDER BY priority DESC, id", sprintID);
    }

    /**
     * @return Every task of the user that is in no sprint, most important first.
     *         Tasks whose sprint no longer exists are included, so none can get lost.
     */
    public List<Task> getBacklogTasks(int userID) {
        return query("SELECT * FROM Task WHERE userId = ? "
                + "AND (sprintId IS NULL OR sprintId NOT IN (SELECT id FROM Sprint)) ORDER BY priority DESC, id", userID);
    }

    private static Integer sprintFor(TaskStatus status, int sprintID) {
        return status == TaskStatus.BACKLOG || sprintID == 0 ? null : Integer.valueOf(sprintID);
    }

    private static String text(LocalDate date) {
        return date != null ? date.toString() : null;
    }

    private boolean update(String sql, Object... values) {
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) stmt.setObject(i + 1, values[i]);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private List<Task> query(String sql, int id) {
        List<Task> tasks = new ArrayList<>();
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet row = stmt.executeQuery()) {
                while (row.next()) {
                    tasks.add(new Task(
                            row.getInt("id"),
                            row.getString("description"),
                            row.getString("status"),
                            row.getInt("priority"),
                            row.getString("dueDate"),
                            row.getString("updatedAt")
                    ));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return tasks;
    }
}
