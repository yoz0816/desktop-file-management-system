package com.filemanagement.server.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO for folder information returned to clients.
 */
public class FolderDto {

    private Integer id;
    private String name;
    private Integer parentId;
    private Integer ownerId;
    private String path;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<FolderDto> subFolders;
    private List<FileDto> files;

    public FolderDto() {}

    // Getters and Setters
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Integer getParentId() { return parentId; }
    public void setParentId(Integer parentId) { this.parentId = parentId; }

    public Integer getOwnerId() { return ownerId; }
    public void setOwnerId(Integer ownerId) { this.ownerId = ownerId; }

    public String getPath() { return path; }
    public void setPath(String path) { this.path = path; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public List<FolderDto> getSubFolders() { return subFolders; }
    public void setSubFolders(List<FolderDto> subFolders) { this.subFolders = subFolders; }

    public List<FileDto> getFiles() { return files; }
    public void setFiles(List<FileDto> files) { this.files = files; }
}
