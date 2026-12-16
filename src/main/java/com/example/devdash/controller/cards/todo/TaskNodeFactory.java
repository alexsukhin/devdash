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
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Creates the rows shown on the task board.
 * Double-click or Enter edits a task, Delete removes it,
 * Ctrl+Left and Ctrl+Right move it between columns.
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

        VBox text = new VBox(description, createDetails(task));
        text.getStyleClass().add("task-text");
        HBox.setHgrow(text, javafx.scene.layout.Priority.ALWAYS);

        HBox row = new HBox(text, createMenu(task));
        row.getStyleClass().add("task");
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
                case LEFT -> { if (event.isShortcutDown()) actions.move(task, -1); }
                case RIGHT -> { if (event.isShortcutDown()) actions.move(task, 1); }
                default -> { return; }
            }
            event.consume();
        });
        setupDrag(row, task);
        return row;
    }

    private Node createDetails(Task task) {
        Priority priority = Priority.getPriority(task.getPriority());
        TextFlow details = new TextFlow(part(priority.getLabel(), priority == Priority.HIGH ? "important" : "dim"));

        LocalDate due = task.getDueDate();
        if (due != null) {
            boolean overdue = due.isBefore(LocalDate.now()) && TaskStatus.of(task.getStatus()) != TaskStatus.DONE;
            details.getChildren().add(part(", ", "dim"));
            details.getChildren().add(part((overdue ? "overdue " : "due ") + due.format(DAY), overdue ? "important" : "dim"));
        }
        String updated = task.getFormattedUpdatedAt();
        if (!updated.isEmpty()) Tooltip.install(details, new Tooltip(updated));
        return details;
    }

    private static Text part(String content, String styleClass) {
        Text text = new Text(content);
        text.getStyleClass().addAll("small", styleClass);
        return text;
    }

    private Button createMenu(Task task) {
        MenuItem edit = new MenuItem("Edit");
        edit.setOnAction(e -> actions.edit(task));
        MenuItem delete = new MenuItem("Delete");
        delete.setOnAction(e -> actions.delete(task));
        ContextMenu menu = new ContextMenu(edit, delete);

        Button button = new Button(null, new FontIcon("fas-ellipsis-h"));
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
