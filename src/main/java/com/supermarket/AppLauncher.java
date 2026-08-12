package com.supermarket;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.util.Objects;

public class AppLauncher extends Application {
    @Override
    public void start(Stage stage) throws Exception {
        Parent root = FXMLLoader.load(Objects.requireNonNull(
                getClass().getResource("/com/supermarket/view/Login.fxml"),
                "Login.fxml not found"
        ));

        Scene scene = new Scene(root, 1180, 740);
        scene.getStylesheets().add(Objects.requireNonNull(
                getClass().getResource("/com/supermarket/css/modern-theme.css")
        ).toExternalForm());

        stage.setTitle("Smart Supermarket Management System - Login");
        stage.setMinWidth(1100);
        stage.setMinHeight(680);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
