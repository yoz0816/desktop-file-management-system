package com.filemanagement.service;

import com.filemanagement.database.DatabaseConnection;
import com.filemanagement.model.User;

import java.io.File;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

public class SystemHealthService {

    public static class SystemHealthReport {
        public long jvmTotalMemory;
        public long jvmFreeMemory;
        public long jvmUsedMemory;
        public String jvmMemoryFormatted;
        public String javaVersion;
        public String osName;

        public long diskTotalSpace;
        public long diskFreeSpace;
        public long diskUsableSpace;
        public String diskSpaceFormatted;

        public String databaseVersion;
        public String activeDatabase;
        public long dbPingLatencyMs;

        public int totalUsers;
        public int totalFiles;
        public int totalFolders;
        public int totalBackups;
        public int totalActivityLogs;
        public Map<String, Integer> categoryDistribution = new LinkedHashMap<>();
    }

    public SystemHealthReport generateReport() {
        SystemHealthReport report = new SystemHealthReport();

        // 1. JVM & System Runtime
        Runtime rt = Runtime.getRuntime();
        report.jvmTotalMemory = rt.totalMemory();
        report.jvmFreeMemory = rt.freeMemory();
        report.jvmUsedMemory = report.jvmTotalMemory - report.jvmFreeMemory;
        report.jvmMemoryFormatted = User.formatBytes(report.jvmUsedMemory) + " used / " + User.formatBytes(report.jvmTotalMemory) + " allocated";
        report.javaVersion = System.getProperty("java.version") + " (" + System.getProperty("java.vendor") + ")";
        report.osName = System.getProperty("os.name") + " " + System.getProperty("os.arch");

        // 2. Storage Disk
        File storageDir = new File("storage");
        report.diskTotalSpace = storageDir.getTotalSpace();
        report.diskFreeSpace = storageDir.getFreeSpace();
        report.diskUsableSpace = storageDir.getUsableSpace();
        report.diskSpaceFormatted = User.formatBytes(report.diskUsableSpace) + " free / " + User.formatBytes(report.diskTotalSpace) + " total";

        // 3. Database & Statistics
        long start = System.currentTimeMillis();
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {

            report.dbPingLatencyMs = System.currentTimeMillis() - start;
            report.activeDatabase = conn.getCatalog();
            report.databaseVersion = conn.getMetaData().getDatabaseProductVersion();

            // Counts
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM users")) {
                if (rs.next()) report.totalUsers = rs.getInt(1);
            }
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM files WHERE is_deleted = FALSE")) {
                if (rs.next()) report.totalFiles = rs.getInt(1);
            }
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM folders WHERE is_deleted = FALSE")) {
                if (rs.next()) report.totalFolders = rs.getInt(1);
            }
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM backups")) {
                if (rs.next()) report.totalBackups = rs.getInt(1);
            }
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM activity_log")) {
                if (rs.next()) report.totalActivityLogs = rs.getInt(1);
            }

            // Category breakdown
            try (ResultSet rs = stmt.executeQuery("SELECT file_category, COUNT(*) FROM files WHERE is_deleted = FALSE GROUP BY file_category")) {
                while (rs.next()) {
                    report.categoryDistribution.put(rs.getString(1), rs.getInt(2));
                }
            }

        } catch (Exception e) {
            report.databaseVersion = "Connection Error: " + e.getMessage();
        }

        return report;
    }
}
