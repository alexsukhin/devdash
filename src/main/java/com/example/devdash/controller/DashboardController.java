package com.example.devdash.controller;

import com.example.devdash.Main;
import com.example.devdash.controller.cards.DashboardCard;
import com.example.devdash.helper.data.Session;
import com.example.devdash.helper.ui.FXMLUtils;
import com.example.devdash.helper.ui.Theme;
import com.example.devdash.model.auth.PreferencesModel;
import com.example.devdash.model.auth.User;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.javafx.FontIcon;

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
            new Panel("Timer", "pomodoro/PomodoroCard", 0, 42),
            new Panel("Tasks", "todo/ToDoCard", 0, 58),
            new Panel("Typing test", "typingtest/TypingTestCard", 1, 42),
            new Panel("GitHub", "github/GitHubCard", 1, 58)
    );

    @FXML private VBox dashboardRows;
    @FXML private Label usernameLabel;
    @FXML private MenuButton viewMenu;
    @FXML private Button themeButton;
    @FXML private FontIcon themeIcon;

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
            dashboardRows.getChildren().add(grid);
        }
        if (dashboardRows.getChildren().isEmpty()) {
            Label empty = new Label("Every panel is hidden. Choose some from the Customize menu.");
            empty.getStyleClass().addAll("dim", "empty");
            dashboardRows.getChildren().add(empty);
        }
    }

    private GridPane createRow(int row) {
        GridPane grid = new GridPane();
        grid.getStyleClass().add("tile-row");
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

            grid.add(cards.get(i).getView(), grid.getColumnConstraints().size() - 1, 0);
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
        themeIcon.setIconLiteral(dark ? "fas-moon" : "fas-sun");
        themeButton.setAccessibleText(dark ? "Switch to the light theme" : "Switch to the dark theme");
        themeButton.getTooltip().setText(themeButton.getAccessibleText());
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
