package com.example.devdash.controller;

import com.example.devdash.Main;
import com.example.devdash.helper.data.Session;
import com.example.devdash.helper.ui.LiquidFill;
import com.example.devdash.helper.ui.Theme;
import com.example.devdash.model.auth.LoginModel;
import com.example.devdash.model.auth.PreferencesModel;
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

    @FXML private LiquidFill liquid;
    @FXML private Label status;
    @FXML private TextField txtUsername;
    @FXML private TextField txtFirstName;
    @FXML private TextField txtLastName;
    @FXML private PasswordField txtPassword;

    @FXML
    public void initialize() {
        liquid.setLevel(0.3);
        liquid.settle();
    }

    /**
     * Validates input, creates the account, and loads the dashboard.
     */
    @FXML
    private void signup() {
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
            PreferencesModel.getInstance().updateDarkMode(user.getID(), Main.getTheme() == Theme.DARK);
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
