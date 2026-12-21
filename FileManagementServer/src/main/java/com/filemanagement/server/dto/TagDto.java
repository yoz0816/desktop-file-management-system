package com.filemanagement.server.dto;

import java.time.LocalDateTime;

/**
 * DTO for tag information.
 */
public class TagDto {

    private Integer tagId;
    private String name;
    private String color;
    private LocalDateTime createdAt;

    public TagDto() {}

    public TagDto(Integer tagId, String name, String color) {
        this.tagId = tagId;
        this.name = name;
        this.color = color;
    }

    // Getters and Setters
    public Integer getTagId() { return tagId; }
    public void setTagId(Integer tagId) { this.tagId = tagId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
