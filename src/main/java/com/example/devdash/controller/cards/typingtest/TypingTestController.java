package com.example.devdash.controller.cards.typingtest;

import com.example.devdash.helper.data.Session;
import com.example.devdash.model.auth.PreferencesModel;
import com.example.devdash.model.typingtest.TypingTest;
import com.example.devdash.model.typingtest.TypingTestModel;
import com.example.devdash.model.typingtest.Word;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

import java.time.format.DateTimeFormatter;

/**
 * Controller for the typing test itself.
 *
 * Author: Alexander Sukhin
 * Version: 18/08/2025
 */
public class TypingTestController implements TypingTestPaneController {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @FXML private VBox rootNode;
    @FXML private TestOptions options;
    @FXML private TextFlow textFlow;
    @FXML private Label status;
    @FXML private Label streakLabel;

    private final TypingTest test = new TypingTest();
    private final TypingTestModel model = new TypingTestModel();
    private final PreferencesModel prefs = PreferencesModel.getInstance();
    private final int userId = Session.getInstance().getUserId();

    @FXML
    public void initialize() {
        options.set(prefs.getTestLength(userId), prefs.getPunctuation(userId));
        options.setOnChange(() -> {
            prefs.updateTestLength(userId, options.getLength());
            prefs.updatePunctuation(userId, options.hasPunctuation());
            restart();
        });

        model.updateStreak(userId, false);
        showStreak();

        rootNode.focusedProperty().addListener((obs, old, focused) -> updateDisplay());
        rootNode.setOnMouseClicked(event -> rootNode.requestFocus());
        rootNode.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) restart();
        });
        rootNode.setOnKeyTyped(event -> {
            String character = event.getCharacter();
            boolean shortcut = event.isShortcutDown() && !event.isAltDown(); // AltGr reports Ctrl and Alt together
            if (event.getTarget() != rootNode || character.length() != 1 || shortcut || test.isFinished()) return;
            event.consume();

            test.typeChar(character.charAt(0));
            if (test.isFinished()) save();
            updateDisplay();
        });
    }

    /**
     * Rebuilds the text. The next letter to type is underlined while the pane has focus.
     */
    private void updateDisplay() {
        textFlow.getChildren().clear();
        Word[] words = test.getWords();
        if (words == null) return;

        int current = test.getCurrentWordIndex();
        boolean active = rootNode.isFocused() && !test.isFinished();
        for (int w = 0; w < words.length; w++) {
            String target = words[w].getTarget();
            String typed = words[w].getTyped();
            int length = Math.max(target.length(), typed.length());
            for (int i = 0; i < length; i++) {
                char letter = i < target.length() ? target.charAt(i) : typed.charAt(i);
                boolean isTyped = i < typed.length();
                boolean right = isTyped && i < target.length() && typed.charAt(i) == target.charAt(i);
                String style = right ? "typed-right" : isTyped || w < current ? "typed-wrong" : "untyped";
                addLetter(letter, style, active && w == current && i == typed.length());
            }
            if (w < words.length - 1) addLetter(' ', "untyped", active && w == current && typed.length() >= target.length());
        }
        status.setText(statusText());
    }

    private void addLetter(char letter, String style, boolean isNext) {
        Text text = new Text(String.valueOf(letter));
        text.getStyleClass().addAll("typing", style);
        if (isNext) text.getStyleClass().add("next");
        textFlow.getChildren().add(text);
    }

    private String statusText() {
        if (test.isFinished()) {
            return String.format("%.0f wpm, %.0f%% of words right, %.1f seconds. Press Esc for another.",
                    test.getWPM(), test.getAccuracyPercent(), test.getElapsedSeconds());
        }
        if (!rootNode.isFocused()) return "Click the text to type.";
        return test.getStartTime() == null ? "Start typing." : "Press Esc to start again.";
    }

    private void save() {
        model.addSession(userId, test.getWords().length, test.hasPunctuation(), test.getStartTime().format(FORMATTER),
                test.getEndTime().format(FORMATTER), test.getWPM(), test.getAccuracyPercent());
        model.updateStreak(userId, true);
        showStreak();
    }

    private void showStreak() {
        int streak = model.getUserStreak(userId);
        streakLabel.setText(streak == 0 ? "" : streak + " day streak");
    }

    private void restart() {
        resetPane();
        rootNode.requestFocus();
    }

    @Override
    public void resetPane() {
        test.reset(options.getLength(), options.hasPunctuation());
        updateDisplay();
    }
}
