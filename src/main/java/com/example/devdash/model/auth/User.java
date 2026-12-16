package com.example.devdash.model.auth;

/**
 * Represents a logged-in user.
 *
 * Author: Alexander Sukhin
 * Version: 04/08/2025
 */
public class User {
    private final String username;
    private final int id;
    private String accessToken;

    /**
     * @param username    The user's username
     * @param accessToken The user's GitHub access token, or null if not linked
     * @param id          The user's ID
     */
    public User(String username, String accessToken, int id) {
        this.username = username;
        this.accessToken = accessToken;
        this.id = id;
    }

    public String getUsername() { return username; }

    public int getID() { return id; }

    public String getAccessToken() { return accessToken; }

    public void setAccessToken(String accessToken) { this.accessToken = accessToken; }
}
