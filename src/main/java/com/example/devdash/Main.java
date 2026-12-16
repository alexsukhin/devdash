package com.example.devdash;

import com.example.devdash.controller.DashboardController;
import com.example.devdash.helper.data.DatabaseException;
import com.example.devdash.helper.data.SqliteConnection;
import com.example.devdash.helper.ui.FXMLUtils;
import com.example.devdash.helper.ui.Theme;
import com.example.devdash.model.auth.PreferencesModel;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.Region;
import javafx.scene.text.Font;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.List;
import java.util.stream.Stream;

/**
 * Initialises and displays the main window.
 *
 * @author Alexander Sukhin
 * @version 04/08/2025
 */
public class Main extends Application {
    private static final String[] FONTS = {
            "Poppins-Light", "Poppins-Regular", "Poppins-Medium"};

    private static Scene scene;
    private static Object controller;
    private static Theme theme;

    /**
     * This method is called when the application is launched.
     * It sets up the primary stage (window) and loads the login page.
     *
     * @param stage The primary window
     * @throws IOException If the FXML file cannot be loaded
     */
    @Override
    public void start(Stage stage) throws IOException {
        try {
            SqliteConnection.getConnection();
        } catch (DatabaseException e) {
            showProblem(e.getMessage());
            Platform.exit();
            return;
        }

        // A small or heavily scaled screen can have less room than the usual size
        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        stage.setTitle("DevDash");
        stage.setScene(createScene(1200, 800));
        stage.setMinWidth(Math.min(980, screen.getWidth()));
        stage.setMinHeight(Math.min(680, screen.getHeight()));
        stage.setWidth(Math.min(1216, screen.getWidth()));
        stage.setHeight(Math.min(840, screen.getHeight()));
        stage.show();
    }

    static void showProblem(String message) {
        loadFonts();
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.CLOSE);
        alert.setTitle("DevDash");
        alert.setHeaderText("DevDash can't start");
        alert.setGraphic(null);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        alert.getDialogPane().setPrefWidth(480);
        alert.getDialogPane().getStylesheets().setAll(stylesheets(Theme.LIGHT));
        alert.showAndWait();
    }

    /**
     * Creates the scene with the login page in it.
     */
    static Scene createScene(double width, double height) throws IOException {
        loadFonts();
        FXMLUtils loaded = FXMLUtils.loadFXML("main/LoginPage");
        controller = loaded.getController();
        scene = new Scene(loaded.getRoot(), width, height);
        changeTheme(PreferencesModel.getInstance().isDarkForEveryone() ? Theme.DARK : Theme.LIGHT);
        return scene;
    }

    private static void loadFonts() {
        for (String name : FONTS) Font.loadFont(Main.class.getResourceAsStream("/fonts/" + name + ".ttf"), 12);
    }

    /**
     * Saves any running timer and closes the database.
     */
    @Override
    public void stop() {
        closeCurrentView();
        SqliteConnection.close();
    }

    /**
     * Changes the root of the primary scene to a new FXML view
     *
     * @param fxml The name of the FXML file to load
     * @throws IOException If the new FXML file cannot be loaded
     */
    public static void setRoot(String fxml) throws IOException {
        FXMLUtils loaded = FXMLUtils.loadFXML(fxml);
        closeCurrentView();
        controller = loaded.getController();
        scene.setRoot(loaded.getRoot());
    }

    private static void closeCurrentView() {
        if (controller instanceof DashboardController dashboard) dashboard.close();
        controller = null;
    }

    /**
     * Switches the current scene's theme to the specified theme.
     *
     * @param theme The theme to apply to the current scene
     */
    public static void changeTheme(Theme theme) {
        Main.theme = theme;
        scene.getStylesheets().setAll(stylesheets(theme));
    }

    public static Theme getTheme() {
        return theme;
    }

    private static List<String> stylesheets(Theme theme) {
        return Stream.of("style.css", theme.getCssFile())
                .map(name -> Main.class.getResource("/css/" + name).toExternalForm()).toList();
    }

    /**
     * Gets the current primary scene.
     *
     * @return The current JavaFX Scene object
     */
    public static Scene getScene() {
        return scene;
    }

    /**
     * Main method which launches the JavaFX application.
     *
     * @param args Command-line arguments.
     */
    public static void main(String[] args) {
        launch();
    }
}
