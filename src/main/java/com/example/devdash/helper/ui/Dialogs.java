package com.example.devdash.helper.ui;

import com.example.devdash.Main;
import javafx.scene.control.Dialog;
import javafx.scene.layout.Region;

/**
 * Makes dialogs use the app's window and current theme.
 */
public final class Dialogs {

    private Dialogs() {
    }

    public static void style(Dialog<?> dialog) {
        dialog.initOwner(Main.getScene().getWindow());
        dialog.setGraphic(null);
        dialog.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        dialog.getDialogPane().getStylesheets().setAll(Main.getScene().getStylesheets());
    }
}
