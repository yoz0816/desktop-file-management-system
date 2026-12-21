package com.filemanagement.model;

import java.sql.Timestamp;

/**
 * Model class representing a user favorite / starred file.
 */
public class Favorite {

    private int favoriteId;
    private int userId;
    private int fileId;
    private Timestamp createdAt;

    public Favorite() {
    }

    public Favorite(int favoriteId, int userId, int fileId, Timestamp createdAt) {
        this.favoriteId = favoriteId;
        this.userId = userId;
        this.fileId = fileId;
        this.createdAt = createdAt;
    }

    public Favorite(int userId, int fileId) {
        this.userId = userId;
        this.fileId = fileId;
    }

    public int getFavoriteId() {
        return favoriteId;
    }

    public void setFavoriteId(int favoriteId) {
        this.favoriteId = favoriteId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public int getFileId() {
        return fileId;
    }

    public void setFileId(int fileId) {
        this.fileId = fileId;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return "Favorite{" +
                "favoriteId=" + favoriteId +
                ", userId=" + userId +
                ", fileId=" + fileId +
                ", createdAt=" + createdAt +
                '}';
    }
}
