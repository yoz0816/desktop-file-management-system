package com.filemanagement.controller;

import com.filemanagement.App;
import com.filemanagement.api.ApiClient;
import com.filemanagement.api.AuthApiService;
import com.filemanagement.model.User;
import com.filemanagement.service.SessionManager;
import com.filemanagement.websocket.WebSocketClient;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class LoginController {

    @FXML private Label formTitleLabel;
    @FXML private Label formSubtitleLabel;
    @FXML private Label alertLabel;
    @FXML private TextField usernameField;
    @FXML private TextField fullNameField;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private TextField passwordTextField;
    @FXML private Button btnTogglePassword;
    @FXML private CheckBox rememberMeCheckBox;
    @FXML private HBox rememberForgotBox;
    @FXML private VBox fullNameBox;
    @FXML private VBox emailBox;
    @FXML private Button submitButton;
    @FXML private Button btnCreateAccount;

    private final AuthApiService authApiService = new AuthApiService();
    private boolean isRegisterMode = false;
    private boolean isPasswordVisible = false;

    @FXML
    public void initialize() {
        setRegisterMode(false);

        // Synchronize masked and plain password fields
        passwordField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (!passwordTextField.getText().equals(newVal)) {
                passwordTextField.setText(newVal);
            }
        });
        passwordTextField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (!passwordField.getText().equals(newVal)) {
                passwordField.setText(newVal);
            }
        });

        // Allow pressing Enter in any text field to submit the form
        usernameField.setOnAction(this::handleSubmit);
        passwordField.setOnAction(this::handleSubmit);
        passwordTextField.setOnAction(this::handleSubmit);
        if (fullNameField != null) fullNameField.setOnAction(e -> {
            if (emailField != null) emailField.requestFocus();
        });
        if (emailField != null) emailField.setOnAction(e -> passwordField.requestFocus());
    }

    @FXML
    private void handleTogglePassword(ActionEvent event) {
        isPasswordVisible = !isPasswordVisible;
        if (isPasswordVisible) {
            passwordTextField.setText(passwordField.getText());
            passwordField.setVisible(false);
            passwordField.setManaged(false);
            passwordTextField.setVisible(true);
            passwordTextField.setManaged(true);
            btnTogglePassword.setText("🙈");
        } else {
            passwordField.setText(passwordTextField.getText());
            passwordTextField.setVisible(false);
            passwordTextField.setManaged(false);
            passwordField.setVisible(true);
            passwordField.setManaged(true);
            btnTogglePassword.setText("👁");
        }
    }

    @FXML
    private void handleForgotPassword(ActionEvent event) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Password Recovery");
        alert.setHeaderText("Forgot your password?");
        alert.setContentText(
            "For security reasons, password resets in this environment must be processed by a System Administrator.\n\n" +
            "• Demo Administrator: username 'admin', password 'Admin@123'\n" +
            "• Or contact your organization IT administrator to reset your account password."
        );
        alert.showAndWait();
    }

    @FXML
    private void handleSubmit(ActionEvent event) {
        String username = usernameField.getText();
        String password = isPasswordVisible ? passwordTextField.getText() : passwordField.getText();

        // Check server connectivity first
        if (!ApiClient.getInstance().testConnection()) {
            showAlert("Cannot connect to server at " + ApiClient.getInstance().getBaseUrl() +
                    ". Please ensure the server is running.", true);
            return;
        }

        if (isRegisterMode) {
            String fullName = fullNameField.getText();
            String email = emailField.getText();
            try {
                authApiService.register(username, email, password, fullName);
                showAlert("Account registered successfully! You may now sign in.", false);
                setRegisterMode(false);
            } catch (Exception e) {
                showAlert(e.getMessage(), true);
            }
        } else {
            try {
                User user = authApiService.login(username, password);
                // Store user in session
                SessionManager.getInstance().setCurrentUser(user);
                // Connect WebSocket for real-time updates
                WebSocketClient.getInstance().connect();
                navigateToDashboard(user);
            } catch (Exception e) {
                showAlert(e.getMessage(), true);
            }
        }
    }

    @FXML
    private void handleToggleMode(ActionEvent event) {
        setRegisterMode(!isRegisterMode);
    }

    @FXML
    private void handleQuickAdmin(ActionEvent event) {
        usernameField.setText("admin");
        passwordField.setText("Admin@123");
        passwordTextField.setText("Admin@123");
        if (isRegisterMode) setRegisterMode(false);
        handleSubmit(event);
    }

    @FXML
    private void handleQuickManager(ActionEvent event) {
        usernameField.setText("manager");
        passwordField.setText("Manager@123");
        passwordTextField.setText("Manager@123");
        if (isRegisterMode) setRegisterMode(false);
        handleSubmit(event);
    }

    @FXML
    private void handleQuickUser(ActionEvent event) {
        usernameField.setText("john_doe");
        passwordField.setText("User@123");
        passwordTextField.setText("User@123");
        if (isRegisterMode) setRegisterMode(false);
        handleSubmit(event);
    }

    private void setRegisterMode(boolean register) {
        this.isRegisterMode = register;
        hideAlert();
        if (register) {
            formTitleLabel.setText("Create Account");
            if (formSubtitleLabel != null) formSubtitleLabel.setText("Sign up for your secure workspace");
            submitButton.setText("➜   Register Account");
            btnCreateAccount.setText("🔙  Already have an account? Sign In");
            if (fullNameBox != null) {
                fullNameBox.setVisible(true);
                fullNameBox.setManaged(true);
            }
            if (emailBox != null) {
                emailBox.setVisible(true);
                emailBox.setManaged(true);
            }
            if (rememberForgotBox != null) {
                rememberForgotBox.setVisible(false);
                rememberForgotBox.setManaged(false);
            }
        } else {
            formTitleLabel.setText("Welcome Back!");
            if (formSubtitleLabel != null) formSubtitleLabel.setText("Please login to continue");
            submitButton.setText("➜   Login");
            btnCreateAccount.setText("👤+  Create New Account");
            if (fullNameBox != null) {
                fullNameBox.setVisible(false);
                fullNameBox.setManaged(false);
            }
            if (emailBox != null) {
                emailBox.setVisible(false);
                emailBox.setManaged(false);
            }
            if (rememberForgotBox != null) {
                rememberForgotBox.setVisible(true);
                rememberForgotBox.setManaged(true);
            }
        }
    }

    private void showAlert(String message, boolean isError) {
        alertLabel.setText(message);
        alertLabel.getStyleClass().removeAll("alert-error", "alert-success");
        alertLabel.getStyleClass().add(isError ? "alert-error" : "alert-success");
        alertLabel.setVisible(true);
        alertLabel.setManaged(true);
    }

    private void hideAlert() {
        alertLabel.setVisible(false);
        alertLabel.setManaged(false);
    }

    private void navigateToDashboard(User user) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/dashboard.fxml"));
            Parent root = loader.load();

            Stage stage = App.getPrimaryStage();
            javafx.geometry.Rectangle2D visualBounds = javafx.stage.Screen.getPrimary().getVisualBounds();
            double width = Math.min(1240, visualBounds.getWidth() * 0.94);
            double height = Math.min(760, visualBounds.getHeight() * 0.92);

            stage.setMinWidth(800);
            stage.setMinHeight(500);
            Scene scene = new Scene(root, width, height);
            scene.getStylesheets().add(getClass().getResource("/css/style.css").toExternalForm());

            stage.setTitle("Secure Multi-User File Management System - Logged in as " + user.getFullName());
            App.setApplicationIcon(stage);
            stage.setScene(scene);
            stage.setX(visualBounds.getMinX() + (visualBounds.getWidth() - width) / 2);
            stage.setY(visualBounds.getMinY() + (visualBounds.getHeight() - height) / 2);
        } catch (Exception e) {
            showAlert("Failed to open Dashboard: " + e.getMessage(), true);
            e.printStackTrace();
        }
    }
}
