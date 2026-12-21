package com.filemanagement.database;

import com.filemanagement.model.User;
import com.filemanagement.service.SessionManager;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;

public class FxmlLoadTestRunner {

    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("Testing JavaFX FXML Resource Parsing...");
        System.out.println("==================================================");

        try {
            // Initialize JavaFX Toolkit in headless mode
            Platform.startup(() -> {});

            // 1. Test Login FXML
            System.out.println("[TEST 1] Loading /fxml/login.fxml...");
            FXMLLoader loginLoader = new FXMLLoader(FxmlLoadTestRunner.class.getResource("/fxml/login.fxml"));
            loginLoader.load();
            System.out.println("  -> /fxml/login.fxml loaded successfully! ✓");

            // 2. Set mock session user for dashboard controller initialization
            User mockAdmin = new User();
            mockAdmin.setId(1);
            mockAdmin.setUsername("admin");
            mockAdmin.setFullName("System Administrator");
            mockAdmin.setRoleName("ADMINISTRATOR");
            SessionManager.getInstance().setCurrentUser(mockAdmin);

            // 3. Test Dashboard FXML
            System.out.println("[TEST 2] Loading /fxml/dashboard.fxml...");
            FXMLLoader dashLoader = new FXMLLoader(FxmlLoadTestRunner.class.getResource("/fxml/dashboard.fxml"));
            dashLoader.load();
            System.out.println("  -> /fxml/dashboard.fxml loaded successfully! ✓");

            System.out.println("==================================================");
            System.out.println("ALL FXML VIEWS PARSED AND LOADED SUCCESSFULLY! ✓");
            System.out.println("==================================================");
            Platform.exit();
            System.exit(0);

        } catch (Exception e) {
            System.err.println("[FXML LOAD FAILURE]: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
