package com.example.devdash.controller.cards.typingtest;

import com.example.devdash.model.auth.LoginModel;
import com.example.devdash.model.typingtest.TypingSession;
import com.example.devdash.model.typingtest.TypingTestModel;
import javafx.fxml.FXML;
import javafx.geometry.HPos;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;

import java.util.List;

/**
 * Controller for the leaderboard: each account's fastest test for the chosen options.
 *
 * Author: Alexander Sukhin
 * Version: 20/08/2025
 */
public class LeaderboardController implements TypingTestPaneController {

    @FXML private TestOptions options;
    @FXML private GridPane table;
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
        table.setVisible(!sessions.isEmpty());
        empty.setVisible(sessions.isEmpty());

        addRow(0, "dim", "", "Name", "wpm", "Words right", "Date");
        for (int i = 0; i < sessions.size(); i++) {
            TypingSession session = sessions.get(i);
            addRow(i + 1, "plain", String.valueOf(i + 1), loginModel.getUsername(session.getUserId()),
                    String.format("%.0f", session.getWpm()), String.format("%.0f%%", session.getAccuracy()),
                    session.getStartTime().split(" ")[0]);
        }
    }

    private void addRow(int row, String styleClass, String... cells) {
        for (int column = 0; column < cells.length; column++) {
            Label label = new Label(cells[column]);
            label.getStyleClass().add(styleClass);
            if (column >= 2) GridPane.setHalignment(label, HPos.RIGHT);
            table.add(label, column, row);
        }
    }
}
