package com.chantier.controller;

import com.chantier.MainApp;
import com.chantier.dao.UtilisateurDAO;
import com.chantier.model.Utilisateur;
import com.chantier.util.SessionManager;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.shape.SVGPath;

import java.io.IOException;
import java.sql.SQLException;

/** Handles the login form and authenticated view transition. */
public class LoginController {
    @FXML
    private TextField loginField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private TextField visiblePasswordField;

    @FXML
    private Button passwordToggleButton;

    @FXML
    private SVGPath passwordEyeSlash;

    @FXML
    private HBox passwordInput;

    @FXML
    private Label errorLabel;

    private final UtilisateurDAO utilisateurDAO = new UtilisateurDAO();
    private boolean passwordVisible;

    @FXML
    private void initialize() {
        visiblePasswordField.textProperty().bindBidirectional(passwordField.textProperty());
        passwordField.focusedProperty().addListener((observable, oldValue, focused) -> updatePasswordFocus());
        visiblePasswordField.focusedProperty().addListener((observable, oldValue, focused) -> updatePasswordFocus());
    }

    @FXML
    private void togglePasswordVisibility() {
        passwordVisible = !passwordVisible;
        passwordField.setVisible(!passwordVisible);
        passwordField.setManaged(!passwordVisible);
        visiblePasswordField.setVisible(passwordVisible);
        visiblePasswordField.setManaged(passwordVisible);
        passwordEyeSlash.setVisible(passwordVisible);
        passwordToggleButton.setAccessibleText(
                passwordVisible ? "Masquer le mot de passe" : "Afficher le mot de passe");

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
        hideError();
        String login = loginField.getText().trim();
        String password = passwordField.getText();
        if (login.isEmpty() || password.isEmpty()) {
            showError("Veuillez saisir votre identifiant et votre mot de passe.");
            return;
        }

        try {
            Utilisateur utilisateur = utilisateurDAO.authentifier(login, password);
            if (utilisateur == null) {
                showError("Identifiant ou mot de passe incorrect.");
                passwordField.clear();
                passwordField.requestFocus();
                return;
            }

            SessionManager.setUtilisateur(utilisateur);
            MainApp.showMainView();
        } catch (SQLException e) {
            showError("Connexion à la base de données impossible : " + e.getMessage());
        } catch (IOException e) {
            SessionManager.clear();
            showError("Impossible d'ouvrir l'application : " + e.getMessage());
        }
    }

    private void updatePasswordFocus() {
        boolean focused = passwordField.isFocused() || visiblePasswordField.isFocused();
        passwordInput.getStyleClass().remove("focused");
        if (focused) {
            passwordInput.getStyleClass().add("focused");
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
