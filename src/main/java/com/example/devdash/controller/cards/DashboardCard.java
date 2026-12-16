package com.example.devdash.controller.cards;

import javafx.scene.Node;

/**
 * Interface for the panels on the dashboard.
 *
 * Author: Alexander Sukhin
 * Version: 04/08/2025
 */
public interface DashboardCard {
    /**
     * @return The root node of the panel
     */
    Node getView();

    /**
     * Stops timers and background work when the user logs out or quits.
     */
    default void close() {
    }
}
