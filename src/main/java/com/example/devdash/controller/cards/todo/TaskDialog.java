package com.example.devdash.controller.cards.todo;

import com.example.devdash.helper.data.Session;
import com.example.devdash.helper.ui.Dialogs;
import com.example.devdash.helper.ui.Priority;
import com.example.devdash.model.todo.Task;
import com.example.devdash.model.todo.TaskModel;
import com.example.devdash.model.todo.TaskStatus;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;

import java.time.LocalDate;

/**
 * Dialog for adding and editing tasks.
 *
 * Author: Alexander Sukhin
 * Version: 31/08/2025
 */
public class TaskDialog {

    private TaskDialog() {
    }

    /**
     * @param task      Task to edit, or null to add one
     * @param sprintId  Selected sprint, or 0 for none. Without one a task can only go in the backlog.
     * @param taskModel Model used to save it
     * @return True if something was saved
     */
    public static boolean show(Task task, int sprintId, TaskModel taskModel) {
        boolean isEdit = task != null;
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Edit task" : "New task");
        dialog.setHeaderText(dialog.getTitle());
        ButtonType save = new ButtonType(isEdit ? "Save" : "Add", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);

        TextField description = new TextField(isEdit ? task.getDescription() : "");
        ComboBox<Priority> priority = new ComboBox<>();
        priority.getItems().addAll(Priority.values());
        priority.setValue(isEdit ? Priority.getPriority(task.getPriority()) : Priority.LOW);
        ComboBox<TaskStatus> status = new ComboBox<>();
        status.getItems().addAll(TaskStatus.values());
        status.setValue(isEdit && sprintId != 0 ? TaskStatus.of(task.getStatus()) : TaskStatus.BACKLOG);
        DatePicker dueDate = new DatePicker(isEdit ? task.getDueDate() : null);

        GridPane grid = new GridPane();
        grid.getStyleClass().add("form");
        grid.addRow(0, new Label("Task"), description);
        grid.addRow(1, new Label("Priority"), priority);
        grid.addRow(2, new Label("Due"), dueDate);
        if (sprintId != 0) grid.addRow(3, new Label("Column"), status);
        dialog.getDialogPane().setContent(grid);
        Dialogs.style(dialog);

        Node saveButton = dialog.getDialogPane().lookupButton(save);
        saveButton.disableProperty().bind(description.textProperty().map(String::isBlank));
        dialog.setOnShown(e -> description.requestFocus());

        if (dialog.showAndWait().orElse(ButtonType.CANCEL) != save) return false;

        String text = description.getText().trim();
        LocalDate due = dueDate.getValue();
        int importance = priority.getValue().getValue();
        if (isEdit) return taskModel.updateTask(task.getId(), text, status.getValue(), importance, due, sprintId);
        return taskModel.addTask(Session.getInstance().getUserId(), text, status.getValue(), importance, due, sprintId);
    }
}
