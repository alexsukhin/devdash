package com.example.devdash.model.todo;

import com.example.devdash.helper.data.TestDatabase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TaskModelTest {

    private static final LocalDate DAY = LocalDate.of(2025, 9, 1);

    @TempDir Path folder;
    private Connection connection;
    private TaskModel tasks;
    private SprintModel sprints;
    private int sprint;

    @BeforeEach
    void open() throws Exception {
        connection = TestDatabase.create(folder);
        tasks = new TaskModel(connection);
        sprints = new SprintModel(connection);
        assertTrue(sprints.addSprint(1, "First", DAY, DAY.plusDays(7)));
        sprint = sprints.getSprintsForUser(1).get(0).getId();
    }

    @AfterEach
    void close() throws Exception {
        connection.close();
    }

    private static List<String> names(List<Task> tasks) {
        return tasks.stream().map(Task::getDescription).toList();
    }

    @Test
    void taskAddedToASprintColumnShowsInThatSprint() {
        tasks.addTask(1, "later", TaskStatus.BACKLOG, 0, null, sprint);
        tasks.addTask(1, "now", TaskStatus.TODO, 1, DAY, sprint);

        assertEquals(List.of("later"), names(tasks.getBacklogTasks(1)));
        assertEquals(List.of("now"), names(tasks.getTasksForSprint(sprint)));
        assertEquals(DAY, tasks.getTasksForSprint(sprint).get(0).getDueDate());
    }

    @Test
    void importantTasksComeFirst() {
        tasks.addTask(1, "low", TaskStatus.BACKLOG, 0, null, 0);
        tasks.addTask(1, "high", TaskStatus.BACKLOG, 2, null, 0);
        assertEquals(List.of("high", "low"), names(tasks.getBacklogTasks(1)));
    }

    @Test
    void movingToTheBacklogLeavesTheSprint() {
        tasks.addTask(1, "task", TaskStatus.IN_PROGRESS, 0, null, sprint);
        int id = tasks.getTasksForSprint(sprint).get(0).getId();

        assertTrue(tasks.moveTask(id, TaskStatus.BACKLOG, sprint));
        assertEquals(List.of(), tasks.getTasksForSprint(sprint));
        assertEquals(List.of("task"), names(tasks.getBacklogTasks(1)));

        assertTrue(tasks.updateTask(id, "renamed", TaskStatus.DONE, 2, null, sprint));
        assertEquals(List.of("renamed"), names(tasks.getTasksForSprint(sprint)));
        assertTrue(tasks.deleteTask(id));
        assertEquals(List.of(), tasks.getTasksForSprint(sprint));
    }

    @Test
    void finishingASprintDeletesDoneTasksAndKeepsTheRest() {
        tasks.addTask(1, "done", TaskStatus.DONE, 0, null, sprint);
        tasks.addTask(1, "unfinished", TaskStatus.IN_PROGRESS, 0, null, sprint);

        assertTrue(sprints.finishSprint(sprint));
        assertEquals(List.of(), sprints.getSprintsForUser(1));
        assertEquals(List.of("unfinished"), names(tasks.getBacklogTasks(1)));
        assertEquals("BACKLOG", tasks.getBacklogTasks(1).get(0).getStatus());
    }

    @Test
    void taskOfAMissingSprintIsNotLost() {
        tasks.addTask(1, "orphan", TaskStatus.TODO, 0, null, 999);
        assertEquals(List.of("orphan"), names(tasks.getBacklogTasks(1)));
    }

    @Test
    void updatedTimeReadsNaturally() {
        Task task = new Task(1, "task", "TODO", 0, "not a date", "2025-09-01 10:00:00");
        LocalDateTime then = LocalDateTime.of(2025, 9, 1, 10, 0);
        assertEquals("Updated just now", task.formatUpdatedAt(then.plusSeconds(59)));
        assertEquals("Updated 1 minute ago", task.formatUpdatedAt(then.plusSeconds(60)));
        assertEquals("Updated 3 hours ago", task.formatUpdatedAt(then.plusHours(3)));
        assertEquals("Updated 2 days ago", task.formatUpdatedAt(then.plusDays(2)));
        assertNull(task.getDueDate());
    }
}
