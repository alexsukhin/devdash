package com.example.devdash.controller.cards.pomodoro;

import com.example.devdash.controller.cards.DashboardCard;
import com.example.devdash.helper.data.Session;
import com.example.devdash.helper.ui.Dialogs;
import com.example.devdash.helper.ui.LiquidFill;
import com.example.devdash.model.auth.PreferencesModel;
import com.example.devdash.model.pomodoro.PomodoroModel;
import com.example.devdash.model.pomodoro.PomodoroTimer;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Controller for the timer panel, which switches between focus and break.
 * The card fills up as the session goes by. Only focus time is saved.
 *
 * Author: Alexander Sukhin
 * Version: 04/08/2025
 */
public class PomodoroCardController implements DashboardCard {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @FXML private StackPane rootNode;
    @FXML private LiquidFill liquid;
    @FXML private HBox digits;
    @FXML private ToggleGroup mode;
    @FXML private ToggleButton focusButton;
    @FXML private ToggleButton breakButton;
    @FXML private Button startButton;
    @FXML private Label timeFocused;

    private final PomodoroModel pomodoroModel = new PomodoroModel();
    private final PreferencesModel prefs = PreferencesModel.getInstance();
    private final int userId = Session.getInstance().getUserId();
    private final PomodoroTimer pomodoroTimer = new PomodoroTimer(prefs.getFocusTime(userId));
    private final Timeline timeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> tick()));

    private Integer currentSessionId; // null unless a focus session has been started

    @FXML
    public void initialize() {
        timeline.setCycleCount(Animation.INDEFINITE);
        mode.selectedToggleProperty().addListener((obs, old, selected) -> {
            if (selected == null) mode.selectToggle(old); // clicking the selected tab keeps it selected
            else if (old != null) reset();
        });
        reset();
    }

    private void tick() {
        pomodoroTimer.oneSecondPassed();
        showTime();
        if (!pomodoroTimer.isFinished()) return;

        endSession(true);
        mode.selectToggle(focusButton.isSelected() ? breakButton : focusButton);
    }

    @FXML
    private void startOrPause() {
        if (timeline.getStatus() == Animation.Status.RUNNING) {
            timeline.pause();
            liquid.setRunning(false);
            startButton.setText("Resume");
            return;
        }
        if (focusButton.isSelected() && currentSessionId == null) {
            currentSessionId = pomodoroModel.startSession(userId, LocalDateTime.now().format(FORMATTER));
        }
        timeline.play();
        liquid.setRunning(true);
        startButton.setText("Pause");
    }

    @FXML
    private void reset() {
        timeline.stop();
        endSession(false);
        pomodoroTimer.setMinuteLength(focusButton.isSelected() ? prefs.getFocusTime(userId) : prefs.getBreakTime(userId));
        pomodoroTimer.reset();
        liquid.setRunning(false);
        showTime();
        startButton.setText("Start");
        timeFocused.setText(focusedToday(pomodoroModel.getTodayTotalDuration(userId)));
    }

    private void showTime() {
        String time = pomodoroTimer.getCurrentTime();
        while (digits.getChildren().size() < time.length()) digits.getChildren().add(new Label());
        digits.getChildren().remove(time.length(), digits.getChildren().size());
        for (int i = 0; i < time.length(); i++) { // a label each, so the time does not shift as it changes
            Label character = (Label) digits.getChildren().get(i);
            character.setText(time.substring(i, i + 1));
            character.getStyleClass().setAll("label", time.charAt(i) == ':' ? "timer-colon" : "timer-digit");
        }
        liquid.setLevel(pomodoroTimer.getProgress());
    }

    private void endSession(boolean completed) {
        if (currentSessionId == null) return;
        pomodoroModel.endSession(currentSessionId, LocalDateTime.now().format(FORMATTER),
                pomodoroTimer.getElapsedSeconds(), completed);
        currentSessionId = null;
    }

    private static String focusedToday(int seconds) {
        int minutes = seconds / 60;
        if (minutes == 0) return "No focus time yet today";
        return "Today's focus: " + (minutes < 60 ? "" : minutes / 60 + " h ") + minutes % 60 + " min";
    }

    /**
     * Lets the user change how long focus and break sessions are.
     */
    @FXML
    private void changeTime() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Timer lengths");
        dialog.setHeaderText(dialog.getTitle());
        Spinner<Integer> focus = new Spinner<>(5, 180, prefs.getFocusTime(userId));
        Spinner<Integer> rest = new Spinner<>(1, 60, prefs.getBreakTime(userId));

        GridPane grid = new GridPane();
        grid.getStyleClass().add("form");
        grid.addRow(0, new Label("Focus, in minutes"), focus);
        grid.addRow(1, new Label("Break, in minutes"), rest);
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        Dialogs.style(dialog);

        if (dialog.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        prefs.updateFocusTime(userId, focus.getValue());
        prefs.updateBreakTime(userId, rest.getValue());
        reset();
    }

    @Override
    public void close() {
        timeline.stop();
        liquid.settle();
        endSession(false);
    }

    @Override
    public Node getView() {
        return rootNode;
    }
}
