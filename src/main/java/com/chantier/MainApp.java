package com.chantier;

import com.chantier.controller.MainController;
import com.chantier.util.AppExecutors;
import com.chantier.util.AppPreferences;
import com.chantier.util.DatabaseConnection;
import com.chantier.util.I18n;
import com.chantier.view.TableContextMenuSupport;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

public class MainApp extends Application {

    private static Stage primaryStage;
    private static MainController activeMainController;
    private static final AtomicBoolean ERROR_DIALOG_VISIBLE = new AtomicBoolean(false);

    @Override
    public void start(Stage stage) throws IOException {
        installGlobalExceptionHandlers();
        Locale.setDefault(AppPreferences.getLocale());
        AppPreferences.ensureFontsLoaded();
        primaryStage = stage;
        primaryStage.setTitle(I18n.get("app.title"));
        primaryStage.setMinWidth(1024);
        primaryStage.setMinHeight(680);
        primaryStage.setResizable(true);

        showLoginView();

        primaryStage.show();
        primaryStage.setFullScreen(false);
    }

    @Override
    public void stop() {
        disposeActiveController();
        AppExecutors.shutdown();
        DatabaseConnection.shutdown();
    }

    public static void showLoginView() throws IOException {
        showView("/fxml/LoginView.fxml", null);
    }

    public static void showMainView() throws IOException {
        showView("/fxml/MainView.fxml", null);
    }

    public static void reloadMainView(String route) throws IOException {
        showView("/fxml/MainView.fxml", route);
    }

    private static void showView(String resource, String initialRoute) throws IOException {
        if (primaryStage == null) {
            throw new IllegalStateException(
                "The application stage has not been initialized."
            );
        }

        URL location = MainApp.class.getResource(resource);
        if (location == null) {
            throw new IOException("FXML resource not found: " + resource);
        }

        disposeActiveController();
        primaryStage.setTitle(I18n.get("app.title"));

        FXMLLoader loader = new FXMLLoader(location, I18n.bundle());
        Parent root = loader.load();

        Object controllerObj = loader.getController();
        if (controllerObj instanceof MainController controller) {
            activeMainController = controller;
            if (initialRoute != null && !initialRoute.isBlank()) {
                controller.openRoute(initialRoute);
            }
        }

        Scene scene = primaryStage.getScene();
        if (scene == null) {
            scene = new Scene(root, 1200, 780);
            primaryStage.setScene(scene);
        } else {
            scene.setRoot(root);
        }
        AppPreferences.applyTo(scene);
    }

    private static void disposeActiveController() {
        MainController controller = activeMainController;
        activeMainController = null;
        if (controller != null) {
            try {
                controller.dispose();
            } catch (RuntimeException ignored) {
                // Nettoyage best-effort avant changement de vue ou arrêt.
            }
        }
    }

    private static void installGlobalExceptionHandlers() {
        Thread.UncaughtExceptionHandler handler = (thread, throwable) -> {
            System.err.println("[UNCAUGHT ERROR] Thread " + thread.getName());
            throwable.printStackTrace(System.err);
            showUnexpectedError(throwable);
        };
        Thread.setDefaultUncaughtExceptionHandler(handler);
        Thread.currentThread().setUncaughtExceptionHandler(handler);
    }

    private static void showUnexpectedError(Throwable throwable) {
        if (!ERROR_DIALOG_VISIBLE.compareAndSet(false, true)) {
            return;
        }
        Runnable show = () -> {
            try {
                Throwable root = throwable;
                while (root.getCause() != null && root.getCause() != root) {
                    root = root.getCause();
                }
                String detail = root.getMessage();
                if (detail == null || detail.isBlank()) {
                    detail = root.getClass().getSimpleName();
                }
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle(I18n.get("common.error"));
                alert.setHeaderText(I18n.get("app.error.unexpected.header"));
                alert.setContentText(detail);
                TableContextMenuSupport.styleDialog(alert);
                alert.showAndWait();
            } finally {
                ERROR_DIALOG_VISIBLE.set(false);
            }
        };
        if (Platform.isFxApplicationThread()) {
            show.run();
        } else {
            Platform.runLater(show);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
