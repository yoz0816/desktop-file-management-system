package com.filemanagement.controller;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Controller for initial Phase 1 JavaFX verification view.
 */
public class MainController implements Initializable {

    @FXML
    private Label systemStatusLabel;

    @FXML
    private Label welcomeLabel;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        welcomeLabel.setText("Secure Multi-User Desktop File Management System");
        
        boolean dbConnected = com.filemanagement.database.DatabaseConnection.testConnection();
        if (dbConnected) {
            String version = com.filemanagement.database.DatabaseConnection.getDatabaseServerVersion();
            systemStatusLabel.setText("MySQL Connected: " + version);
            systemStatusLabel.setStyle("-fx-background-color: #065f46; -fx-text-fill: #6ee7b7;");
        } else {
            systemStatusLabel.setText("MySQL Connection Failed! Check settings.");
            systemStatusLabel.setStyle("-fx-background-color: #7f1d1d; -fx-text-fill: #fca5a5;");
        }
    }
}
