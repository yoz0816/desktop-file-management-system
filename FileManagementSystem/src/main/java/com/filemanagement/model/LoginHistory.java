package com.filemanagement.model;

import java.sql.Timestamp;

/**
 * Model class representing a user login event / session record.
 */
public class LoginHistory {

    private int loginId;
    private Integer userId;
    private Timestamp loginTime;
    private Timestamp logoutTime;
    private String loginStatus; // SUCCESS / FAILED
    private String ipAddress;
    private String failureReason;
    private String username; // Optional join field for display

    public LoginHistory() {
    }

    public LoginHistory(int loginId, Integer userId, Timestamp loginTime, Timestamp logoutTime,
                        String loginStatus, String ipAddress, String failureReason) {
        this.loginId = loginId;
        this.userId = userId;
        this.loginTime = loginTime;
        this.logoutTime = logoutTime;
        this.loginStatus = loginStatus;
        this.ipAddress = ipAddress;
        this.failureReason = failureReason;
    }

    public int getLoginId() {
        return loginId;
    }

    public void setLoginId(int loginId) {
        this.loginId = loginId;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public Timestamp getLoginTime() {
        return loginTime;
    }

    public void setLoginTime(Timestamp loginTime) {
        this.loginTime = loginTime;
    }

    public Timestamp getLogoutTime() {
        return logoutTime;
    }

    public void setLogoutTime(Timestamp logoutTime) {
        this.logoutTime = logoutTime;
    }

    public String getLoginStatus() {
        return loginStatus;
    }

    public void setLoginStatus(String loginStatus) {
        this.loginStatus = loginStatus;
    }

    public String getIpAddress() {
        return ipAddress != null ? ipAddress : "127.0.0.1";
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public void setFailureReason(String failureReason) {
        this.failureReason = failureReason;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getFormattedDuration() {
        if (loginTime == null || logoutTime == null) {
            return "Active / Unknown";
        }
        long diffSec = (logoutTime.getTime() - loginTime.getTime()) / 1000;
        if (diffSec < 60) return diffSec + "s";
        if (diffSec < 3600) return (diffSec / 60) + "m " + (diffSec % 60) + "s";
        return (diffSec / 3600) + "h " + ((diffSec % 3600) / 60) + "m";
    }
}
