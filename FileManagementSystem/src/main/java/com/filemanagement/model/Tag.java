package com.filemanagement.model;

import java.sql.Timestamp;

/**
 * Model class representing a user custom tag / label.
 */
public class Tag {

    private int tagId;
    private int userId;
    private String name;
    private String color; // Hex color code, e.g. #3b82f6
    private Timestamp createdAt;

    public Tag() {
    }

    public Tag(int tagId, int userId, String name, String color, Timestamp createdAt) {
        this.tagId = tagId;
        this.userId = userId;
        this.name = name;
        this.color = color;
        this.createdAt = createdAt;
    }

    public Tag(int tagId, int userId, String name, String color) {
        this.tagId = tagId;
        this.userId = userId;
        this.name = name;
        this.color = color;
    }

    public Tag(int userId, String name, String color) {
        this.userId = userId;
        this.name = name;
        this.color = color;
    }

    public int getTagId() {
        return tagId;
    }

    public void setTagId(int tagId) {
        this.tagId = tagId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getColor() {
        return color != null && !color.isBlank() ? color : "#3b82f6";
    }

    public void setColor(String color) {
        this.color = color;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return name;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Tag tag = (Tag) o;
        return tagId == tag.tagId;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(tagId);
    }
}
