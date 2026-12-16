package com.example.devdash.controller.cards.typingtest;

/**
 * Interface for the panes inside the typing panel.
 *
 * Author: Alexander Sukhin
 * Version: 20/08/2025
 */
public interface TypingTestPaneController {

    /**
     * Called each time the pane is shown.
     */
    void resetPane();

    /**
     * Called when the pane is hidden or the user logs out.
     */
    default void close() {
    }
}
