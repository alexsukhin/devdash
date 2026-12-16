package com.example.devdash.controller;

import com.example.devdash.Main;
import com.example.devdash.controller.cards.DashboardCard;
import com.example.devdash.helper.data.Session;
import com.example.devdash.helper.ui.FXMLUtils;
import com.example.devdash.helper.ui.Theme;
import com.example.devdash.model.auth.PreferencesModel;
import com.example.devdash.model.auth.User;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Controller for the Dashboard view.
 * Loads the four panels, lays them out in two rows and lets the user hide any of them.
 *
 * Author: Alexander Sukhin
 * Version: 04/08/2025
 */
public class DashboardController {

    /** A panel's menu name, layout file, row, and share of that row's width. */
    private record Panel(String name, String fxml, int row, double width) {
    }

    private static final List<Panel> PANELS = List.of(
            new Panel("Tasks", "todo/ToDoCard", 0, 74),
            new Panel("Timer", "pomodoro/PomodoroCard", 0, 26),
            new Panel("Typing test", "typingtest/TypingTestCard", 1, 45),
            new Panel("GitHub", "github/GitHubCard", 1, 55)
    );

    @FXML private VBox dashboardRows;
    @FXML private Label usernameLabel;
    @FXML private MenuButton viewMenu;
    @FXML private Button themeButton;

    private final PreferencesModel preferencesModel = PreferencesModel.getInstance();
    private final User user = Session.getInstance().getUser();
    private final List<DashboardCard> cards = new ArrayList<>();
    private final List<CheckMenuItem> menuItems = new ArrayList<>();

    /**
     * Called automatically after the FXML file is loaded.
     *
     * @throws IOException If loading any FXML file fails
     */
    @FXML
    public void initialize() throws IOException {
        usernameLabel.setText(user.getUsername());
        switchTheme(preferencesModel.getDarkMode(user.getID()));

        for (Panel panel : PANELS) {
            cards.add((DashboardCard) FXMLUtils.loadFXML(panel.fxml()).getController());

            CheckMenuItem menuItem = new CheckMenuItem(panel.name());
            menuItem.setSelected(true);
            menuItem.selectedProperty().addListener((obs, oldVal, newVal) -> updateLayout());
            menuItems.add(menuItem);
        }
        viewMenu.getItems().setAll(menuItems);
        updateLayout();
    }

    /**
     * Lays out the visible panels. A panel on its own takes the whole row,
     * and a row on its own takes the whole window.
     */
    private void updateLayout() {
        dashboardRows.getChildren().clear();
        for (int row = 0; row < 2; row++) {
            GridPane grid = createRow(row);
            if (grid.getChildren().isEmpty()) continue;
            VBox.setVgrow(grid, Priority.ALWAYS);
            if (!dashboardRows.getChildren().isEmpty()) grid.getStyleClass().add("below");
            dashboardRows.getChildren().add(grid);
        }
        if (dashboardRows.getChildren().isEmpty()) {
            Label empty = new Label("Every panel is hidden. Choose some from the View menu.");
            empty.getStyleClass().addAll("dim", "empty");
            dashboardRows.getChildren().add(empty);
        }
    }

    private GridPane createRow(int row) {
        GridPane grid = new GridPane();
        grid.setMinHeight(0);
        grid.setPrefHeight(100);
        RowConstraints height = new RowConstraints();
        height.setPercentHeight(100);
        grid.getRowConstraints().add(height);

        List<Integer> visible = new ArrayList<>();
        double total = 0;
        for (int i = 0; i < PANELS.size(); i++) {
            if (PANELS.get(i).row() != row || !menuItems.get(i).isSelected()) continue;
            visible.add(i);
            total += PANELS.get(i).width();
        }
        for (int i : visible) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(PANELS.get(i).width() / total * 100);
            grid.getColumnConstraints().add(column);

            Node view = cards.get(i).getView();
            view.getStyleClass().remove("divided");
            if (i != visible.get(0)) view.getStyleClass().add("divided");
            grid.add(view, grid.getColumnConstraints().size() - 1, 0);
        }
        return grid;
    }

    /**
     * Switches between dark and light and saves the choice.
     */
    @FXML
    private void updateTheme() {
        boolean dark = !preferencesModel.getDarkMode(user.getID());
        preferencesModel.updateDarkMode(user.getID(), dark);
        switchTheme(dark);
    }

    private void switchTheme(boolean dark) {
        Main.changeTheme(dark ? Theme.DARK : Theme.LIGHT);
        themeButton.setText(dark ? "Light theme" : "Dark theme");
    }

    /**
     * Logs out and goes back to the login page.
     *
     * @throws IOException if loading the LoginPage FXML fails
     */
    @FXML
    private void switchToLogin() throws IOException {
        Main.setRoot("main/LoginPage");
        Main.changeTheme(Theme.LIGHT);
        Session.getInstance().clear();
    }

    /**
     * Stops every panel's timers and background work.
     */
    public void close() {
        cards.forEach(DashboardCard::close);
    }
}
