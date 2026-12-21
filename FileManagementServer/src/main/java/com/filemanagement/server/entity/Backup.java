package com.filemanagement.server.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * JPA entity mapping to the existing 'backups' table.
 */
@Entity
@Table(name = "backups")
public class Backup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "backup_name", nullable = false)
    private String backupName;

    @Column(name = "backup_path", nullable = false, length = 500)
    private String backupPath;

    @Column(name = "backup_type", nullable = false)
    @Enumerated(EnumType.STRING)
    private BackupType backupType;

    @Column(name = "backup_size", nullable = false)
    private Long backupSize;

    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    private BackupStatus status = BackupStatus.COMPLETED;

    @Column(name = "created_by", nullable = false)
    private Integer createdBy;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", insertable = false, updatable = false)
    private User creator;

    public enum BackupType {
        DATABASE, FULL, STORAGE
    }

    public enum BackupStatus {
        COMPLETED, FAILED, IN_PROGRESS, RESTORED
    }

    public Backup() {}

    // Getters and Setters
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getBackupName() { return backupName; }
    public void setBackupName(String backupName) { this.backupName = backupName; }

    public String getBackupPath() { return backupPath; }
    public void setBackupPath(String backupPath) { this.backupPath = backupPath; }

    public BackupType getBackupType() { return backupType; }
    public void setBackupType(BackupType backupType) { this.backupType = backupType; }

    public Long getBackupSize() { return backupSize; }
    public void setBackupSize(Long backupSize) { this.backupSize = backupSize; }

    public BackupStatus getStatus() { return status; }
    public void setStatus(BackupStatus status) { this.status = status; }

    public Integer getCreatedBy() { return createdBy; }
    public void setCreatedBy(Integer createdBy) { this.createdBy = createdBy; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public User getCreator() { return creator; }
    public void setCreator(User creator) { this.creator = creator; }
}
