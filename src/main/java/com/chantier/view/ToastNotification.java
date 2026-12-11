package com.chantier.view;

import com.chantier.util.AppPreferences;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.stage.Popup;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

import java.util.Map;
import java.util.WeakHashMap;

/** Small, non-blocking application toast for successful actions. */
public final class ToastNotification {
    private static final Map<Window, Popup> OPEN = new WeakHashMap<>();

    private ToastNotification() { }

    public static void show(Node anchor, String message) {
        show(anchor, message, null, null);
    }

    public static void show(String message) {
        for (Window window : Window.getWindows()) {
            if (window instanceof Stage && window.isShowing()
                    && window.getScene() != null && window.getScene().getRoot() != null) {
                show(window.getScene().getRoot(), message);
                return;
            }
        }
    }

    public static void show(Node anchor, String message, String actionText, Runnable action) {
        if (anchor == null || anchor.getScene() == null || anchor.getScene().getWindow() == null) return;
        Window window = anchor.getScene().getWindow();
        Popup previous = OPEN.remove(window);
        if (previous != null) previous.hide();

        Label text = new Label(message == null ? "" : message);
        text.setWrapText(true);
        text.getStyleClass().add("toast-message");
        HBox toast = new HBox(12, text);
        toast.setPadding(new Insets(12, 16, 12, 16));
        toast.setMaxWidth(480);
        toast.getStyleClass().add("toast-notification");
        AppPreferences.applyThemeClass(toast);
        toast.setNodeOrientation(AppPreferences.getNodeOrientation());
        HBox.setHgrow(text, Priority.ALWAYS);
        if (actionText != null && action != null) {
            Button button = new Button(actionText);
            button.getStyleClass().add("toast-action");
            button.setOnAction(event -> action.run());
            toast.getChildren().add(button);
        }

        Popup popup = new Popup();
        popup.setAutoFix(true);
        popup.setAutoHide(true);
        popup.setOnHidden(event -> OPEN.remove(window, popup));
        popup.getContent().add(toast);
        popup.show(window);
        if (popup.getScene() != null) {
            AppPreferences.applyTo(popup.getScene());
        }
        toast.applyCss();
        toast.autosize();
        Bounds bounds = anchor.localToScreen(anchor.getBoundsInLocal());
        double x = bounds == null ? window.getX() + window.getWidth() - toast.prefWidth(-1) - 28
                : Math.max(bounds.getMinX(), bounds.getMaxX() - toast.prefWidth(-1) - 16);
        double y = bounds == null ? window.getY() + 24 : bounds.getMinY() + 16;
        popup.setX(x);
        popup.setY(y);
        OPEN.put(window, popup);

        PauseTransition delay = new PauseTransition(Duration.seconds(2.65));
        delay.setOnFinished(event -> {
            FadeTransition fade = new FadeTransition(Duration.millis(350), toast);
            fade.setFromValue(1);
            fade.setToValue(0);
            fade.setOnFinished(done -> {
                popup.hide();
                OPEN.remove(window, popup);
            });
            fade.play();
        });
        delay.play();
    }
}
