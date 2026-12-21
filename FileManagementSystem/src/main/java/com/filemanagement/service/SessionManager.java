package com.filemanagement.service;

import com.filemanagement.model.User;

public class SessionManager {

    private static SessionManager instance;
    private User currentUser;
    private int currentLoginId = -1;

    private SessionManager() {}

    public static synchronized SessionManager getInstance() {
        if (instance == null) {
            instance = new SessionManager();
        }
        return instance;
    }

    public void setCurrentUser(User user) {
        this.currentUser = user;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public int getCurrentLoginId() {
        return currentLoginId;
    }

    public void setCurrentLoginId(int currentLoginId) {
        this.currentLoginId = currentLoginId;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public boolean isAdmin() {
        return currentUser != null && currentUser.isAdmin();
    }

    public boolean isManager() {
        return currentUser != null && currentUser.isManager();
    }

    public void logout() {
        this.currentUser = null;
        this.currentLoginId = -1;
    }
}
