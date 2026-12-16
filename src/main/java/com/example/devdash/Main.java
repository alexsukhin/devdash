package com.example.devdash;

import com.example.devdash.controller.DashboardController;
import com.example.devdash.helper.data.SqliteConnection;
import com.example.devdash.helper.ui.FXMLUtils;
import com.example.devdash.helper.ui.Theme;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.text.Font;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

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

    /**
     * This method is called when the application is launched.
     * It sets up the primary stage (window) and loads the login page.
     *
     * @param stage The primary window
     * @throws IOException If the FXML file cannot be loaded
     */
    @Override
    public void start(Stage stage) throws IOException {
        stage.setTitle("DevDash");
        stage.setMinWidth(980);
        stage.setMinHeight(680);
        stage.setScene(createScene(1200, 800));
        stage.show();
    }

    /**
     * Creates the scene with the login page in it.
     */
    static Scene createScene(double width, double height) throws IOException {
        for (String name : FONTS) {
            try (InputStream font = Main.class.getResourceAsStream("/fonts/" + name + ".ttf")) {
                Font.loadFont(font, 12);
            }
        }
        FXMLUtils loaded = FXMLUtils.loadFXML("main/LoginPage");
        controller = loaded.getController();
        scene = new Scene(loaded.getRoot(), width, height);
        changeTheme(Theme.LIGHT);
        return scene;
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
        scene.getStylesheets().setAll(stylesheet("style.css"), stylesheet(theme.getCssFile()));
    }

    private static String stylesheet(String name) {
        return Objects.requireNonNull(Main.class.getResource("/css/" + name)).toExternalForm();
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
