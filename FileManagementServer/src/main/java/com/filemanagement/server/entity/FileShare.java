package com.filemanagement.server.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * JPA entity mapping to the existing 'file_sharing' table.
 */
@Entity
@Table(name = "file_sharing",
       uniqueConstraints = @UniqueConstraint(columnNames = {"file_id", "shared_by_user_id", "shared_with_user_id"}))
public class FileShare {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "file_id", nullable = false)
    private Integer fileId;

    @Column(name = "shared_by_user_id", nullable = false)
    private Integer sharedByUserId;

    @Column(name = "shared_with_user_id", nullable = false)
    private Integer sharedWithUserId;

    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    private ShareStatus status = ShareStatus.ACTIVE;

    @Column(name = "shared_at", updatable = false)
    private LocalDateTime sharedAt;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "file_id", insertable = false, updatable = false)
    private FileRecord file;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shared_by_user_id", insertable = false, updatable = false)
    private User sharedByUser;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shared_with_user_id", insertable = false, updatable = false)
    private User sharedWithUser;

    public enum ShareStatus {
        ACTIVE, REVOKED, EXPIRED
    }

    public FileShare() {}

    // Getters and Setters
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Integer getFileId() { return fileId; }
    public void setFileId(Integer fileId) { this.fileId = fileId; }

    public Integer getSharedByUserId() { return sharedByUserId; }
    public void setSharedByUserId(Integer sharedByUserId) { this.sharedByUserId = sharedByUserId; }

    public Integer getSharedWithUserId() { return sharedWithUserId; }
    public void setSharedWithUserId(Integer sharedWithUserId) { this.sharedWithUserId = sharedWithUserId; }

    public ShareStatus getStatus() { return status; }
    public void setStatus(ShareStatus status) { this.status = status; }

    public LocalDateTime getSharedAt() { return sharedAt; }
    public void setSharedAt(LocalDateTime sharedAt) { this.sharedAt = sharedAt; }

    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }

    public FileRecord getFile() { return file; }
    public void setFile(FileRecord file) { this.file = file; }

    public User getSharedByUser() { return sharedByUser; }
    public void setSharedByUser(User sharedByUser) { this.sharedByUser = sharedByUser; }

    public User getSharedWithUser() { return sharedWithUser; }
    public void setSharedWithUser(User sharedWithUser) { this.sharedWithUser = sharedWithUser; }
}
