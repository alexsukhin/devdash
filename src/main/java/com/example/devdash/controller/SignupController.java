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
 * Controller for the signup view.
 * Handles signup logic and form validation.
 *
 * @author Alexander Sukhin
 * @version 04/08/2025
 */
public class SignupController {

    private final LoginModel loginModel = LoginModel.getInstance();

    @FXML private Label status;
    @FXML private TextField txtUsername;
    @FXML private TextField txtFirstName;
    @FXML private TextField txtLastName;
    @FXML private PasswordField txtPassword;

    @FXML
    public void initialize() {
        if (!loginModel.isDbConnected()) status.setText("The database could not be opened.");
    }

    /**
     * Validates input, creates the account, and loads the dashboard.
     */
    @FXML
    private void signup() {
        if (!loginModel.isDbConnected()) return;
        try {
            if (!txtUsername.getText().isBlank() && loginModel.doesUserExist(txtUsername.getText())) {
                status.setText("That username is taken.");
                return;
            }
            User user = loginModel.signup(txtUsername.getText(), txtFirstName.getText(),
                    txtLastName.getText(), txtPassword.getText());
            if (user == null) {
                status.setText("Fill in every field.");
                return;
            }
            Session.getInstance().setUser(user);
            Main.setRoot("main/Dashboard");
        } catch (SQLException | IOException e) {
            status.setText("Something went wrong while creating the account.");
            e.printStackTrace();
        }
    }

    @FXML
    private void switchToLogin() throws IOException {
        Main.setRoot("main/LoginPage");
    }
}
