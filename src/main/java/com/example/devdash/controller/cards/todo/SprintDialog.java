package com.example.devdash.controller.cards.todo;

import com.example.devdash.helper.ui.Dialogs;
import com.example.devdash.model.todo.SprintModel;
import javafx.event.ActionEvent;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;

import java.time.LocalDate;

/**
 * Dialog for creating a sprint.
 *
 * Author: Alexander Sukhin
 * Version: 31/08/2025
 */
public class SprintDialog {

    private SprintDialog() {
    }

    /**
     * @param userId      User the sprint belongs to
     * @param sprintModel Model used to save it
     * @return True if a sprint was created
     */
    public static boolean show(int userId, SprintModel sprintModel) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("New sprint");
        dialog.setHeaderText(dialog.getTitle());
        ButtonType create = new ButtonType("Create", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(create, ButtonType.CANCEL);

        TextField name = new TextField();
        DatePicker start = new DatePicker(LocalDate.now());
        DatePicker end = new DatePicker(LocalDate.now().plusWeeks(2));
        Label error = new Label();
        error.getStyleClass().add("important");

        GridPane grid = new GridPane();
        grid.getStyleClass().add("form");
        grid.addRow(0, new Label("Name"), name);
        grid.addRow(1, new Label("Starts"), start);
        grid.addRow(2, new Label("Ends"), end);
        grid.add(error, 1, 3);
        dialog.getDialogPane().setContent(grid);
        Dialogs.style(dialog);

        Node createButton = dialog.getDialogPane().lookupButton(create);
        createButton.addEventFilter(ActionEvent.ACTION, event -> {
            String problem = problem(name.getText(), start.getValue(), end.getValue());
            if (problem == null) return;
            error.setText(problem);
            event.consume(); // keeps the dialog open
        });
        dialog.setOnShown(e -> name.requestFocus());

        return dialog.showAndWait().orElse(ButtonType.CANCEL) == create
                && sprintModel.addSprint(userId, name.getText().trim(), start.getValue(), end.getValue());
    }

    private static String problem(String name, LocalDate start, LocalDate end) {
        if (name.isBlank()) return "Give the sprint a name.";
        if (start == null || end == null) return "Choose a start and an end date.";
        if (start.isBefore(LocalDate.now())) return "The sprint can't start in the past.";
        if (end.isBefore(start)) return "The sprint can't end before it starts.";
        return null;
    }
}
