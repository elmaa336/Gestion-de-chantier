package com.chantier.controller;

import com.chantier.MainApp;
import com.chantier.dao.UtilisateurDAO;
import com.chantier.model.Utilisateur;
import com.chantier.util.SessionManager;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.io.IOException;
import java.sql.SQLException;

/** Handles the login form and authenticated view transition. */
public class LoginController {
    @FXML
    private TextField loginField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Label errorLabel;

    private final UtilisateurDAO utilisateurDAO = new UtilisateurDAO();

    @FXML
    private void handleLogin() {
        String login = loginField.getText().trim();
        String password = passwordField.getText();
        if (login.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Veuillez saisir votre identifiant et votre mot de passe.");
            return;
        }

        try {
            Utilisateur utilisateur = utilisateurDAO.authentifier(login, password);
            if (utilisateur == null) {
                errorLabel.setText("Identifiant ou mot de passe incorrect.");
                passwordField.clear();
                passwordField.requestFocus();
                return;
            }

            SessionManager.setUtilisateur(utilisateur);
            MainApp.showMainView();
        } catch (SQLException e) {
            errorLabel.setText("Connexion à la base de données impossible : " + e.getMessage());
        } catch (IOException e) {
            SessionManager.clear();
            errorLabel.setText("Impossible d'ouvrir l'application : " + e.getMessage());
        }
    }
}
