package com.chantier.controller;

import com.chantier.MainApp;
import com.chantier.model.Utilisateur;
import com.chantier.service.UtilisateurService;
import com.chantier.util.DatabaseException;
import com.chantier.util.UserSession;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.shape.SVGPath;

import java.io.IOException;

/** Handles the login form and authenticated view transition. */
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

    private final UtilisateurService utilisateurService = new UtilisateurService();
    private boolean passwordVisible;

    @FXML
    private void initialize() {
        visiblePasswordField.textProperty().bindBidirectional(passwordField.textProperty());
    }

    @FXML
    private void handleUsernameAction() {
        (passwordVisible ? visiblePasswordField : passwordField).requestFocus();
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
        UserSession.getInstance().clear();
        hideError();
        String login = usernameField.getText().trim();
        String password = passwordField.getText();
        if (login.isEmpty() || password.isEmpty()) {
            showError("Veuillez saisir votre identifiant et votre mot de passe.");
            return;
        }

        try {
            Utilisateur utilisateur = utilisateurService.authentifier(login, password);
            if (utilisateur == null) {
                showError("Identifiant ou mot de passe incorrect.");
                passwordField.clear();
                passwordField.requestFocus();
                return;
            }

            String roleName = utilisateurService.nomRole(utilisateur.getIdRole());
            if (roleName == null || roleName.isBlank()) {
                showError("Le rôle associé à ce compte est introuvable.");
                return;
            }
            UserSession.getInstance().setUtilisateur(utilisateur, roleName);
            MainApp.showMainView();
        } catch (DatabaseException e) {
            showError(e.getMessage());
        } catch (IOException e) {
            UserSession.getInstance().clear();
            showError("Impossible d'ouvrir l'application : " + e.getMessage());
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
