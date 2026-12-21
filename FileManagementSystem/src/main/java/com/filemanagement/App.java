package com.filemanagement;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * JavaFX Application entry point.
 */
public class App extends Application {

    private static Stage primaryStage;

    @Override
    public void start(Stage stage) throws IOException {
        primaryStage = stage;
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
        Parent root = loader.load();

        javafx.geometry.Rectangle2D visualBounds = javafx.stage.Screen.getPrimary().getVisualBounds();
        double width = Math.min(960, visualBounds.getWidth() * 0.90);
        double height = Math.min(620, visualBounds.getHeight() * 0.90);

        Scene scene = new Scene(root, width, height);
        scene.getStylesheets().add(getClass().getResource("/css/style.css").toExternalForm());

        stage.setTitle("File Management System");
        setApplicationIcon(stage);
        stage.setScene(scene);
        stage.setMinWidth(820);
        stage.setMinHeight(520);
        stage.setX(visualBounds.getMinX() + (visualBounds.getWidth() - width) / 2);
        stage.setY(visualBounds.getMinY() + (visualBounds.getHeight() - height) / 2);
        stage.show();
    }

    public static void setApplicationIcon(Stage stage) {
        if (stage == null) return;
        try {
            stage.getIcons().clear();
            var icon256 = App.class.getResourceAsStream("/images/app-icon.png");
            if (icon256 != null) {
                stage.getIcons().add(new javafx.scene.image.Image(icon256));
            }
            var icon64 = App.class.getResourceAsStream("/images/app-icon-64.png");
            if (icon64 != null) {
                stage.getIcons().add(new javafx.scene.image.Image(icon64));
            }
            var icon32 = App.class.getResourceAsStream("/images/app-icon-32.png");
            if (icon32 != null) {
                stage.getIcons().add(new javafx.scene.image.Image(icon32));
            }
            var icon16 = App.class.getResourceAsStream("/images/app-icon-16.png");
            if (icon16 != null) {
                stage.getIcons().add(new javafx.scene.image.Image(icon16));
            }
        } catch (Exception ignored) {}
    }

    public static Stage getPrimaryStage() {
        return primaryStage;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
