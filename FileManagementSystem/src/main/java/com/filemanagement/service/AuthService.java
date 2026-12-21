package com.filemanagement.service;

import com.filemanagement.dao.ActivityLogDao;
import com.filemanagement.dao.UserDao;
import com.filemanagement.model.ActivityLog;
import com.filemanagement.model.User;
import com.filemanagement.util.PasswordUtil;

import java.sql.SQLException;

public class AuthService {

    private final UserDao userDao = new UserDao();
    private final ActivityLogDao activityLogDao = new ActivityLogDao();
    private final com.filemanagement.dao.LoginHistoryDao loginHistoryDao = new com.filemanagement.dao.LoginHistoryDao();

    /**
     * Authenticate user with username and plain text password.
     */
    public User login(String username, String plainPassword) throws Exception {
        if (username == null || username.trim().isEmpty() || plainPassword == null || plainPassword.isEmpty()) {
            throw new IllegalArgumentException("Username and password cannot be empty.");
        }

        User user = userDao.findByUsername(username.trim());
        if (user == null) {
            loginHistoryDao.recordLogin(null, "FAILED", "127.0.0.1", "Username not found: " + username.trim());
            throw new IllegalArgumentException("Invalid username or password.");
        }

        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            loginHistoryDao.recordLogin(user.getId(), "FAILED", "127.0.0.1", "Account " + user.getStatus());
            throw new IllegalStateException("Your account is " + user.getStatus() + ". Please contact an administrator.");
        }

        if (!PasswordUtil.verifyPassword(plainPassword, user.getPasswordHash())) {
            loginHistoryDao.recordLogin(user.getId(), "FAILED", "127.0.0.1", "Invalid password attempt");
            throw new IllegalArgumentException("Invalid username or password.");
        }

        // Update last login
        userDao.updateLastLogin(user.getId());

        // Set session
        SessionManager.getInstance().setCurrentUser(user);

        // Record successful login history
        int loginId = loginHistoryDao.recordLogin(user.getId(), "SUCCESS", "127.0.0.1", null);
        SessionManager.getInstance().setCurrentLoginId(loginId);

        // Audit log
        activityLogDao.log(new ActivityLog(
            user.getId(), "LOGIN", "SYSTEM", user.getId(), user.getUsername(), "User logged in successfully"
        ));

        return user;
    }

    /**
     * Register a new standard user.
     */
    public boolean register(String username, String email, String password, String fullName) throws Exception {
        if (username == null || username.trim().length() < 3) {
            throw new IllegalArgumentException("Username must be at least 3 characters.");
        }
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("Valid email is required.");
        }
        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters.");
        }

        User existing = userDao.findByUsername(username.trim());
        if (existing != null) {
            throw new IllegalArgumentException("Username is already taken.");
        }

        User newUser = new User();
        newUser.setUsername(username.trim());
        newUser.setEmail(email.trim());
        newUser.setPasswordHash(PasswordUtil.hashPassword(password));
        newUser.setFullName(fullName != null && !fullName.trim().isEmpty() ? fullName.trim() : username.trim());
        newUser.setRoleId(3); // Default standard USER role
        newUser.setStatus("ACTIVE");
        newUser.setStorageQuota(1073741824L); // 1 GB default
        newUser.setUsedStorage(0L);

        boolean created = userDao.createUser(newUser);
        if (created) {
            activityLogDao.log(new ActivityLog(
                newUser.getId(), "USER_MANAGEMENT", "USER", newUser.getId(), newUser.getUsername(), "New account registered"
            ));
        }
        return created;
    }

    public void logout() {
        int loginId = SessionManager.getInstance().getCurrentLoginId();
        if (loginId > 0) {
            loginHistoryDao.recordLogout(loginId);
        }
        User current = SessionManager.getInstance().getCurrentUser();
        if (current != null) {
            activityLogDao.log(new ActivityLog(
                current.getId(), "LOGOUT", "SYSTEM", current.getId(), current.getUsername(), "User logged out"
            ));
            SessionManager.getInstance().logout();
        }
    }
}
