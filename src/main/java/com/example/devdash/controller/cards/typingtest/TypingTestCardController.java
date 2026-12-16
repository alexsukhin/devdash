package com.example.devdash.controller.cards.typingtest;

import com.example.devdash.controller.cards.DashboardCard;
import com.example.devdash.helper.ui.FXMLUtils;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Controller for the typing panel, which switches between the test,
 * the user's progress and the leaderboard.
 *
 * Author: Alexander Sukhin
 * Version: 20/08/2025
 */
public class TypingTestCardController implements DashboardCard {

    @FXML private VBox rootNode;
    @FXML private StackPane contentPane;
    @FXML private ToggleGroup tabs;
    @FXML private ToggleButton testTab;
    @FXML private ToggleButton progressTab;
    @FXML private ToggleButton leaderboardTab;

    private final Map<ToggleButton, FXMLUtils> panes = new HashMap<>();

    @FXML
    public void initialize() throws IOException {
        panes.put(testTab, FXMLUtils.loadFXML("typingtest/TypingTest"));
        panes.put(progressTab, FXMLUtils.loadFXML("typingtest/Stats"));
        panes.put(leaderboardTab, FXMLUtils.loadFXML("typingtest/Leaderboard"));

        tabs.selectedToggleProperty().addListener((obs, old, selected) -> {
            if (selected == null) tabs.selectToggle(old);
            else if (old != null) {
                close();
                show((ToggleButton) selected);
            }
        });
        show(testTab);
    }

    private void show(ToggleButton tab) {
        FXMLUtils pane = panes.get(tab);
        contentPane.getChildren().setAll(pane.getRoot());
        ((TypingTestPaneController) pane.getController()).resetPane();
    }

    @Override
    public void close() {
        panes.values().forEach(pane -> ((TypingTestPaneController) pane.getController()).close());
    }

    @Override
    public Node getView() {
        return rootNode;
    }
}
