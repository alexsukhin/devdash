package com.example.devdash.controller.cards.typingtest;

import com.example.devdash.model.auth.LoginModel;
import com.example.devdash.model.typingtest.TypingSession;
import com.example.devdash.model.typingtest.TypingTestModel;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Controller for the leaderboard: each account's fastest test for the chosen options.
 *
 * Author: Alexander Sukhin
 * Version: 20/08/2025
 */
public class LeaderboardController implements TypingTestPaneController {

    private static final double[] WIDTHS = {24, 100, 50, 76, 92};

    @FXML private TestOptions options;
    @FXML private ScrollPane scroll;
    @FXML private VBox table;
    @FXML private Label empty;

    private final TypingTestModel typingModel = new TypingTestModel();
    private final LoginModel loginModel = LoginModel.getInstance();

    @FXML
    public void initialize() {
        options.setOnChange(this::resetPane);
    }

    @Override
    public void resetPane() {
        List<TypingSession> sessions = typingModel.getQuickestSessions(options.getLength(), options.hasPunctuation());
        table.getChildren().clear();
        scroll.setVisible(!sessions.isEmpty());
        empty.setVisible(sessions.isEmpty());

        addRow("leaderboard-heading", "#", "Name", "WPM", "Accuracy", "Date");
        for (int i = 0; i < sessions.size(); i++) {
            TypingSession session = sessions.get(i);
            addRow(i % 2 == 0 ? "session-box" : "session-plain", String.valueOf(i + 1), loginModel.getUsername(session.getUserId()),
                    String.format("%.0f", session.getWpm()), String.format("%.0f%%", session.getAccuracy()), session.getDay());
        }
    }

    private void addRow(String styleClass, String... cells) {
        HBox row = new HBox();
        row.getStyleClass().addAll("session", styleClass);
        for (int i = 0; i < cells.length; i++) {
            Label cell = new Label(cells[i]);
            cell.setMinWidth(i == 1 ? 0 : WIDTHS[i]);
            cell.setPrefWidth(WIDTHS[i]);
            if (i == 1) HBox.setHgrow(cell, Priority.ALWAYS);
            if (i == 1) cell.setMaxWidth(Double.MAX_VALUE);
            cell.setAlignment(i < 2 ? Pos.CENTER_LEFT : Pos.CENTER_RIGHT);
            row.getChildren().add(cell);
        }
        table.getChildren().add(row);
    }
}
