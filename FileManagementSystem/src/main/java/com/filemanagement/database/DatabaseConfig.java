package com.filemanagement.database;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Centralized configuration holder for database connection properties.
 * Loads settings from database.properties or uses secure defaults.
 */
public class DatabaseConfig {

    private static final String PROPERTIES_FILE = "/database.properties";

    private static String url = "jdbc:mysql://localhost:3306/file_management_system?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static String user = "root";
    private static String password = "MyPassword123";
    private static String driver = "com.mysql.cj.jdbc.Driver";

    static {
        loadProperties();
    }

    private static void loadProperties() {
        Properties prop = new Properties();

        // 1. Try loading from classpath inside JAR
        try (InputStream input = DatabaseConfig.class.getResourceAsStream(PROPERTIES_FILE)) {
            if (input != null) {
                prop.load(input);
            }
        } catch (IOException ignored) {}

        // 2. Check for external database.properties in current directory (overrides internal config)
        java.io.File externalFile = new java.io.File("database.properties");
        if (externalFile.exists() && externalFile.canRead()) {
            try (InputStream extInput = new java.io.FileInputStream(externalFile)) {
                prop.load(extInput);
                System.out.println("Loaded database configuration from external database.properties");
            } catch (IOException e) {
                System.err.println("Warning: Could not read external database.properties: " + e.getMessage());
            }
        }

        url = System.getProperty("db.url", prop.getProperty("db.url", url));
        user = System.getProperty("db.user", prop.getProperty("db.user", user));
        password = System.getProperty("db.password", prop.getProperty("db.password", password));
        driver = System.getProperty("db.driver", prop.getProperty("db.driver", driver));
    }

    public static String getUrl() {
        return url;
    }

    public static void setUrl(String newUrl) {
        url = newUrl;
    }

    public static String getUser() {
        return user;
    }

    public static void setUser(String newUser) {
        user = newUser;
    }

    public static String getPassword() {
        return password;
    }

    public static void setPassword(String newPassword) {
        password = newPassword;
    }

    public static String getDriver() {
        return driver;
    }

    public static void setDriver(String newDriver) {
        driver = newDriver;
    }
}
