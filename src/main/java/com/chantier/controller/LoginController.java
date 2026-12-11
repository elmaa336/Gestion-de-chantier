package com.chantier.controller;

import com.chantier.MainApp;
import com.chantier.model.Utilisateur;
import com.chantier.service.UtilisateurService;
import com.chantier.util.AppExecutors;
import com.chantier.util.AppPreferences;
import com.chantier.util.DatabaseException;
import com.chantier.util.I18n;
import com.chantier.util.UserSession;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.shape.SVGPath;

import java.io.IOException;

/** Handles the login form and authenticated view transition without blocking the UI thread. */
public class LoginController {
    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private TextField visiblePasswordField;

    @FXML
    private Button togglePasswordBtn;

    @FXML
    private HBox passwordInput;

    @FXML
    private SVGPath passwordEyeSlash;

    @FXML
    private Label errorLabel;

    @FXML
    private Button loginSubmitButton;

    @FXML
    private Button themeToggleButton;

    @FXML
    private Button languageToggleButton;

    private final UtilisateurService utilisateurService = new UtilisateurService();
    private boolean passwordVisible;
    private boolean authenticating;

    private record AuthOutcome(Utilisateur utilisateur, String roleName) { }

    @FXML
    private void initialize() {
        visiblePasswordField.textProperty().bindBidirectional(passwordField.textProperty());
        bindPasswordFocusRing();
        refreshPreferenceButtons();
    }

    private void bindPasswordFocusRing() {
        Runnable syncFocus = () -> {
            if (passwordInput == null) {
                return;
            }
            boolean focused = passwordField.isFocused() || visiblePasswordField.isFocused();
            if (focused) {
                if (!passwordInput.getStyleClass().contains("focused")) {
                    passwordInput.getStyleClass().add("focused");
                }
            } else {
                passwordInput.getStyleClass().remove("focused");
            }
        };
        passwordField.focusedProperty().addListener((obs, oldVal, newVal) -> syncFocus.run());
        visiblePasswordField.focusedProperty().addListener((obs, oldVal, newVal) -> syncFocus.run());
    }

    @FXML
    private void handleToggleTheme() {
        AppPreferences.toggleTheme();
        refreshPreferenceButtons();
    }

    @FXML
    private void handleToggleLanguage() {
        if (authenticating) {
            return;
        }
        AppPreferences.toggleLanguage();
        try {
            MainApp.showLoginView();
        } catch (IOException e) {
            showError(I18n.format("login.error.open_app", e.getMessage()));
        }
    }

    private void refreshPreferenceButtons() {
        if (themeToggleButton != null) {
            boolean light = AppPreferences.isLightTheme();
            themeToggleButton.setText((light ? "☾ " : "☀ ")
                    + I18n.get(light ? "theme.toggle.to_dark" : "theme.toggle.to_light"));
            themeToggleButton.setTooltip(new Tooltip(
                    I18n.get(light ? "theme.tooltip.to_dark" : "theme.tooltip.to_light")));
        }
        if (languageToggleButton != null) {
            languageToggleButton.setText("🌐 " + I18n.get("lang.toggle.label"));
            languageToggleButton.setTooltip(new Tooltip(I18n.get("lang.toggle.tooltip")));
        }
    }

    @FXML
    private void handleUsernameAction() {
        if (passwordField.getText().isEmpty()) {
            (passwordVisible ? visiblePasswordField : passwordField).requestFocus();
        } else {
            handleLogin();
        }
    }

    @FXML
    private void handleTogglePassword() {
        passwordVisible = !passwordVisible;
        passwordField.setVisible(!passwordVisible);
        passwordField.setManaged(!passwordVisible);
        visiblePasswordField.setVisible(passwordVisible);
        visiblePasswordField.setManaged(passwordVisible);
        passwordEyeSlash.setVisible(passwordVisible);
        togglePasswordBtn.setAccessibleText(
                I18n.get(passwordVisible ? "login.password.hide" : "login.password.show"));

        if (passwordVisible) {
            visiblePasswordField.requestFocus();
            visiblePasswordField.positionCaret(visiblePasswordField.getText().length());
        } else {
            passwordField.requestFocus();
            passwordField.positionCaret(passwordField.getText().length());
        }
    }

    @FXML
    private void handleLogin() {
        if (authenticating) {
            return;
        }
        UserSession.getInstance().clear();
        hideError();
        String login = usernameField.getText() == null ? "" : usernameField.getText().trim();
        String password = passwordField.getText() == null ? "" : passwordField.getText();
        if (login.isEmpty() || password.isEmpty()) {
            showError(I18n.get("login.error.empty"));
            return;
        }

        setBusy(true);
        Task<AuthOutcome> authTask = new Task<>() {
            @Override
            protected AuthOutcome call() throws DatabaseException {
                Utilisateur utilisateur = utilisateurService.authentifier(login, password);
                if (utilisateur == null) {
                    return null;
                }
                String roleName = utilisateurService.nomRole(utilisateur.getIdRole());
                return new AuthOutcome(utilisateur, roleName);
            }
        };

        authTask.setOnSucceeded(event -> {
            setBusy(false);
            AuthOutcome outcome = authTask.getValue();
            if (outcome == null || outcome.utilisateur() == null) {
                showError(I18n.get("login.error.invalid"));
                passwordField.clear();
                (passwordVisible ? visiblePasswordField : passwordField).requestFocus();
                return;
            }
            if (outcome.roleName() == null || outcome.roleName().isBlank()) {
                showError(I18n.get("login.error.role_missing"));
                return;
            }
            UserSession.getInstance().setUtilisateur(outcome.utilisateur(), outcome.roleName());
            try {
                MainApp.showMainView();
            } catch (IOException e) {
                UserSession.getInstance().clear();
                showError(I18n.format("login.error.open_app", e.getMessage()));
            }
        });

        authTask.setOnFailed(event -> {
            setBusy(false);
            Throwable ex = authTask.getException();
            String message = ex == null || ex.getMessage() == null || ex.getMessage().isBlank()
                    ? I18n.get("users.error.generic")
                    : ex.getMessage();
            showError(message);
        });

        AppExecutors.submit(authTask);
    }

    private void setBusy(boolean busy) {
        authenticating = busy;
        usernameField.setDisable(busy);
        passwordField.setDisable(busy);
        visiblePasswordField.setDisable(busy);
        togglePasswordBtn.setDisable(busy);
        if (loginSubmitButton != null) {
            loginSubmitButton.setDisable(busy);
            loginSubmitButton.setText(I18n.get(busy ? "login.submitting" : "login.submit"));
        }
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setManaged(true);
        errorLabel.setVisible(true);
    }

    private void hideError() {
        errorLabel.setText("");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}
