package com.filemanagement.server.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Request DTO for sharing a file with another user.
 */
public class ShareRequest {

    @NotNull(message = "File ID is required")
    private Integer fileId;

    @NotBlank(message = "Target username is required")
    private String targetUsername;

    private Boolean canView = true;
    private Boolean canDownload = true;
    private Boolean canEdit = false;
    private Boolean canDelete = false;
    private Boolean canShare = false;

    public ShareRequest() {}

    // Getters and Setters
    public Integer getFileId() { return fileId; }
    public void setFileId(Integer fileId) { this.fileId = fileId; }

    public String getTargetUsername() { return targetUsername; }
    public void setTargetUsername(String targetUsername) { this.targetUsername = targetUsername; }

    public Boolean getCanView() { return canView; }
    public void setCanView(Boolean canView) { this.canView = canView; }

    public Boolean getCanDownload() { return canDownload; }
    public void setCanDownload(Boolean canDownload) { this.canDownload = canDownload; }

    public Boolean getCanEdit() { return canEdit; }
    public void setCanEdit(Boolean canEdit) { this.canEdit = canEdit; }

    public Boolean getCanDelete() { return canDelete; }
    public void setCanDelete(Boolean canDelete) { this.canDelete = canDelete; }

    public Boolean getCanShare() { return canShare; }
    public void setCanShare(Boolean canShare) { this.canShare = canShare; }
}
