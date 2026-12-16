package com.example.devdash.controller;

import com.example.devdash.Main;
import com.example.devdash.helper.data.Session;
import com.example.devdash.model.auth.LoginModel;
import com.example.devdash.model.auth.User;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.io.IOException;
import java.sql.SQLException;

/**
 * Controller for the login view.
 * Handles login logic and form validation.
 *
 * @author Alexander Sukhin
 * @version 04/08/2025
 */
public class LoginController {

    private final LoginModel loginModel = LoginModel.getInstance();

    @FXML private Label status;
    @FXML private TextField txtUsername;
    @FXML private PasswordField txtPassword;

    @FXML
    public void initialize() {
        if (!loginModel.isDbConnected()) status.setText("The database could not be opened.");
    }

    /**
     * Validates input, checks the password, and loads the dashboard if it is right.
     */
    @FXML
    private void login() {
        if (!loginModel.isDbConnected()) return;
        if (txtUsername.getText().isBlank() || txtPassword.getText().isEmpty()) {
            status.setText("Enter your username and password.");
            return;
        }
        try {
            User user = loginModel.login(txtUsername.getText(), txtPassword.getText());
            if (user == null) {
                status.setText("That username and password don't match.");
                txtPassword.clear();
                return;
            }
            Session.getInstance().setUser(user);
            Main.setRoot("main/Dashboard");
        } catch (SQLException | IOException e) {
            status.setText("Something went wrong while logging in.");
            e.printStackTrace();
        }
    }

    @FXML
    private void switchToSignup() throws IOException {
        Main.setRoot("main/SignupPage");
    }
}
