package com.example.devdash.controller.cards.typingtest;

import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;

/**
 * Row of choices for test length and punctuation, used by the test and the leaderboard.
 */
public class TestOptions extends HBox {

    private static final int[] LENGTHS = {10, 25, 50};

    private final ToggleGroup lengths = new ToggleGroup();
    private final ToggleButton punctuation = new ToggleButton("punctuation");
    private Runnable onChange = () -> { };

    public TestOptions() {
        getStyleClass().add("options");
        for (int length : LENGTHS) {
            ToggleButton button = new ToggleButton(String.valueOf(length));
            button.setUserData(length);
            button.setToggleGroup(lengths);
            getChildren().add(button);
        }
        getChildren().add(new Label("words"));
        getChildren().add(punctuation);
        getChildren().stream().filter(node -> node instanceof ToggleButton).forEach(button -> button.getStyleClass().add("option"));
        lengths.selectToggle(lengths.getToggles().get(0));

        lengths.selectedToggleProperty().addListener((obs, old, selected) -> {
            if (selected == null) lengths.selectToggle(old);
            else if (old != null) onChange.run();
        });
        punctuation.setOnAction(e -> onChange.run());
    }

    /**
     * Sets the choices without calling the change action.
     */
    public void set(int length, boolean hasPunctuation) {
        Runnable action = onChange;
        onChange = () -> { };
        lengths.getToggles().stream().filter(t -> t.getUserData().equals(length)).findFirst().ifPresent(lengths::selectToggle);
        punctuation.setSelected(hasPunctuation);
        onChange = action;
    }

    public void setOnChange(Runnable action) {
        onChange = action;
    }

    public int getLength() {
        return (int) lengths.getSelectedToggle().getUserData();
    }

    public boolean hasPunctuation() {
        return punctuation.isSelected();
    }
}
