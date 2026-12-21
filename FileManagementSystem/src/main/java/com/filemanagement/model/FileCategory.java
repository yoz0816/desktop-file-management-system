package com.filemanagement.model;

public enum FileCategory {
    DOCUMENTS("Documents", "storage/documents"),
    IMAGES("Images", "storage/images"),
    VIDEOS("Videos", "storage/videos"),
    PDF("PDF", "storage/pdf"),
    SPREADSHEETS("Spreadsheets", "storage/spreadsheets"),
    OTHER("Other", "storage/other");

    private final String displayName;
    private final String folderPath;

    FileCategory(String displayName, String folderPath) {
        this.displayName = displayName;
        this.folderPath = folderPath;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getFolderPath() {
        return folderPath;
    }

    public static FileCategory fromExtension(String extension) {
        if (extension == null) return OTHER;
        String ext = extension.toLowerCase().replace(".", "");
        return switch (ext) {
            case "pdf" -> PDF;
            case "doc", "docx", "txt", "rtf", "odt", "md" -> DOCUMENTS;
            case "jpg", "jpeg", "png", "gif", "bmp", "svg", "webp" -> IMAGES;
            case "mp4", "mkv", "avi", "mov", "wmv", "flv" -> VIDEOS;
            case "xls", "xlsx", "csv", "ods" -> SPREADSHEETS;
            default -> OTHER;
        };
    }
}
