package com.chantier;

import javafx.fxml.FXMLLoader;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class MainApp extends Application {
    private static Stage primaryStage;

    @Override
    public void start(Stage stage) throws IOException {
        primaryStage = stage;
        primaryStage.setTitle("Gestion de Chantier");
        primaryStage.setMinWidth(1024);
        primaryStage.setMinHeight(680);
        showLoginView();
        primaryStage.show();
    }

    public static void showLoginView() throws IOException {
        showView("/fxml/LoginView.fxml");
    }

    public static void showMainView() throws IOException {
        showView("/fxml/MainView.fxml");
    }

   private static void showView(String resource) throws IOException {
    if (primaryStage == null) {
        throw new IllegalStateException(
                "The application stage has not been initialized."
        );
    }

    var location = MainApp.class.getResource(resource);

    if (location == null) {
        throw new IOException("FXML introuvable : " + resource);
    }

    FXMLLoader loader = new FXMLLoader(location);

    try {
        Parent root = loader.load();
        primaryStage.setScene(new Scene(root, 1200, 780));
    } catch (IOException | RuntimeException e) {
        e.printStackTrace();
        throw e;
    }
}

    public static void main(String[] args) {
        launch(args);
    }
}
