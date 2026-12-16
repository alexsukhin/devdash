package com.example.devdash.controller.cards.todo;

import com.example.devdash.helper.ui.Priority;
import com.example.devdash.model.todo.Task;
import com.example.devdash.model.todo.TaskStatus;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.MouseButton;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Creates the rows shown on the task board.
 * Double-click or Enter edits a task, Delete removes it,
 * the arrow keys go to a task nearby, and Ctrl+Left and Ctrl+Right move the task between columns.
 *
 * Author: Alexander Sukhin
 * Version: 31/08/2025
 */
public class TaskNodeFactory {

    /** What the board does when a task is used. */
    public interface Actions {
        void edit(Task task);

        void delete(Task task);

        void move(Task task, int columns);

        /** Moves the focus, not the task. */
        void step(Node row, int columns, int rows);
    }

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM");

    private final Actions actions;

    public TaskNodeFactory(Actions actions) {
        this.actions = actions;
    }

    public Node createTaskNode(Task task) {
        Label description = new Label(task.getDescription());
        description.setWrapText(true);
        description.setMinHeight(Label.USE_PREF_SIZE);

        HBox top = new HBox(createTag(task), createSpacer(), createMenu(task));
        top.getStyleClass().add("task-top");

        VBox row = new VBox(top, description);
        if (task.getDueDate() != null) row.getChildren().add(createDueDate(task));
        String updated = task.getFormattedUpdatedAt();
        if (!updated.isEmpty()) Tooltip.install(row, new Tooltip(updated));
        row.getStyleClass().add("task");
        if (isDone(task)) row.getStyleClass().add("done");
        row.setUserData(task.getId());
        row.setFocusTraversable(true);
        row.setOnMouseClicked(event -> {
            row.requestFocus();
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) actions.edit(task);
        });
        row.setOnKeyPressed(event -> {
            if (event.getTarget() != row) return; // the menu button handles its own keys
            switch (event.getCode()) {
                case ENTER -> actions.edit(task);
                case DELETE -> actions.delete(task);
                case UP -> actions.step(row, 0, -1);
                case DOWN -> actions.step(row, 0, 1);
                case LEFT -> { if (event.isShortcutDown()) actions.move(task, -1); else actions.step(row, -1, 0); }
                case RIGHT -> { if (event.isShortcutDown()) actions.move(task, 1); else actions.step(row, 1, 0); }
                default -> { return; }
            }
            event.consume();
        });
        setupDrag(row, task);
        return row;
    }

    private static Label createTag(Task task) {
        Priority priority = Priority.getPriority(task.getPriority());
        Label tag = new Label(priority.getLabel());
        tag.getStyleClass().addAll("task-priority", "priority-" + priority.name().toLowerCase());
        return tag;
    }

    private static Node createSpacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);
        return spacer;
    }

    private static Label createDueDate(Task task) {
        LocalDate due = task.getDueDate();
        Label label = new Label("Due " + due.format(DAY));
        label.getStyleClass().add("small");
        label.setWrapText(true);
        label.setMinHeight(Label.USE_PREF_SIZE);
        if (due.isBefore(LocalDate.now()) && !isDone(task)) {
            label.setText("Overdue, " + due.format(DAY));
            label.setGraphic(new FontIcon("fas-exclamation-triangle"));
            label.getStyleClass().add("important");
        }
        return label;
    }

    private static boolean isDone(Task task) {
        return TaskStatus.of(task.getStatus()) == TaskStatus.DONE;
    }

    private Button createMenu(Task task) {
        MenuItem edit = new MenuItem("Edit");
        edit.setOnAction(e -> actions.edit(task));
        MenuItem delete = new MenuItem("Delete");
        delete.setOnAction(e -> actions.delete(task));
        ContextMenu menu = new ContextMenu(edit, delete);

        Button button = new Button(null, new FontIcon("fas-ellipsis-v"));
        button.getStyleClass().add("quiet");
        button.setFocusTraversable(false); // Enter and Delete on the task do the same
        button.setOnAction(e -> menu.show(button, Side.BOTTOM, 0, 0));
        return button;
    }

    private void setupDrag(Node row, Task task) {
        row.setOnDragDetected(event -> {
            Dragboard db = row.startDragAndDrop(TransferMode.MOVE);
            ClipboardContent content = new ClipboardContent();
            content.putString(String.valueOf(task.getId()));
            db.setContent(content);
            row.setOpacity(0.5);
            event.consume();
        });
        row.setOnDragDone(event -> {
            row.setOpacity(1);
            event.consume();
        });
    }
}
