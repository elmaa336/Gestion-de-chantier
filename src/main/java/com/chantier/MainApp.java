
package com.chantier;

import javafx.fxml.FXMLLoader;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

public class MainApp extends Application {

    private static Stage primaryStage;

    @Override
    public void start(Stage stage) throws IOException {
        primaryStage = stage;
        primaryStage.setTitle("Gestion de Chantier");
        primaryStage.setMinWidth(1024);
        primaryStage.setMinHeight(680);
        primaryStage.setResizable(true);

        showLoginView();

        primaryStage.show();
        primaryStage.setFullScreen(false);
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

        URL location = MainApp.class.getResource(resource);

        if (location == null) {
            throw new IOException("FXML resource not found: " + resource);
        }

        FXMLLoader loader = new FXMLLoader(location);
        Parent root = loader.load();

        Scene scene = primaryStage.getScene();

        if (scene == null) {
            primaryStage.setScene(new Scene(root, 1200, 780));
        } else {
            scene.setRoot(root);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
