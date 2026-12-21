package com.filemanagement.model;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class ItemEntry {
    private final boolean isFolder;
    private final int id;
    private final String name;
    private final String category;
    private final long size;
    private final String ownerName;
    private final Timestamp modifiedAt;
    private final Folder folder;
    private final FileRecord fileRecord;
    private boolean starred = false;
    private List<Tag> tags = new ArrayList<>();

    public ItemEntry(Folder folder) {
        this.isFolder = true;
        this.id = folder.getId();
        this.name = "📁  " + folder.getName();
        this.category = "Folder";
        this.size = 0;
        this.ownerName = folder.getOwnerName() != null ? folder.getOwnerName() : "System";
        this.modifiedAt = folder.getUpdatedAt() != null ? folder.getUpdatedAt() : folder.getCreatedAt();
        this.folder = folder;
        this.fileRecord = null;
    }

    public ItemEntry(FileRecord fileRecord) {
        this.isFolder = false;
        this.id = fileRecord.getId();
        String icon = switch (fileRecord.getFileCategory()) {
            case PDF -> "📑  ";
            case DOCUMENTS -> "📄  ";
            case IMAGES -> "🖼️  ";
            case VIDEOS -> "🎥  ";
            case SPREADSHEETS -> "📊  ";
            case OTHER -> "📦  ";
        };
        this.name = icon + fileRecord.getFilename();
        this.category = fileRecord.getFileCategory().getDisplayName();
        this.size = fileRecord.getFileSize();
        this.ownerName = fileRecord.getOwnerName() != null ? fileRecord.getOwnerName() : "User";
        this.modifiedAt = fileRecord.getUpdatedAt() != null ? fileRecord.getUpdatedAt() : fileRecord.getCreatedAt();
        this.folder = null;
        this.fileRecord = fileRecord;
    }

    public boolean isFolder() {
        return isFolder;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getRawName() {
        return isFolder ? folder.getName() : fileRecord.getFilename();
    }

    public String getCategory() {
        return category;
    }

    public String getFormattedSize() {
        return isFolder ? "--" : User.formatBytes(size);
    }

    public String getOwnerName() {
        return ownerName;
    }

    public Timestamp getModifiedAt() {
        return modifiedAt;
    }

    public Folder getFolder() {
        return folder;
    }

    public FileRecord getFileRecord() {
        return fileRecord;
    }

    public boolean isStarred() {
        return starred;
    }

    public void setStarred(boolean starred) {
        this.starred = starred;
    }

    public List<Tag> getTags() {
        return tags;
    }

    public void setTags(List<Tag> tags) {
        this.tags = tags != null ? tags : new ArrayList<>();
    }

    public void addTag(Tag tag) {
        if (tag != null && !tags.contains(tag)) {
            tags.add(tag);
        }
    }

    public long getSize() {
        return size;
    }

    public String getExtension() {
        if (isFolder || fileRecord == null) return "";
        return fileRecord.getExtension();
    }

    public boolean isEncrypted() {
        if (isFolder || fileRecord == null) return false;
        String fn = fileRecord.getFilename();
        return fn != null && fn.toLowerCase().endsWith(".enc");
    }

    public boolean hasTag(int tagId) {
        if (tags == null) return false;
        for (Tag t : tags) {
            if (t.getTagId() == tagId) return true;
        }
        return false;
    }
}
