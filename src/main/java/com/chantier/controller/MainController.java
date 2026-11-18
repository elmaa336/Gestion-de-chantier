package com.chantier.controller;

import com.chantier.MainApp;
import com.chantier.dao.UtilisateurDAO;
import com.chantier.model.Utilisateur;
import com.chantier.util.DatabaseConnection;
import com.chantier.util.SessionManager;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Handles application navigation and the utilisateurs management view. */
public class MainController {
    @FXML
    private Label userInfoLabel;

    @FXML
    private StackPane contentArea;

    private final UtilisateurDAO utilisateurDAO = new UtilisateurDAO();
    private final Map<Integer, String> roleNames = new HashMap<>();
    private TableView<Utilisateur> utilisateurTable;
    private TextField nomField;
    private TextField loginField;
    private PasswordField passwordField;
    private ComboBox<RoleOption> roleBox;
    private CheckBox actifCheckBox;
    private Label statusLabel;
    private Utilisateur selectedUtilisateur;

    @FXML
    private void initialize() {
        Utilisateur utilisateur = SessionManager.getUtilisateur();
        if (utilisateur == null) {
            userInfoLabel.setText("Session non authentifiée");
            return;
        }

        try {
            userInfoLabel.setText(utilisateur.getNom() + " · " + findRoleName(utilisateur.getIdRole()));
        } catch (SQLException e) {
            userInfoLabel.setText(utilisateur.getNom() + " · Rôle indisponible : " + e.getMessage());
        }
    }

    @FXML
    private void handleNavigation(ActionEvent event) {
        Button button = (Button) event.getSource();
        Object destination = button.getUserData();
        if ("users".equals(destination)) {
            showUsers();
        } else if ("dashboard".equals(destination)) {
            showDashboard();
        } else {
            showPlaceholder(button.getText());
        }
    }

    @FXML
    private void handleLogout() {
        SessionManager.clear();
        try {
            MainApp.showLoginView();
        } catch (IOException e) {
            throw new IllegalStateException("Unable to return to the login view.", e);
        }
    }

    private void showDashboard() {
        VBox welcomeCard = new VBox(14);
        welcomeCard.getStyleClass().addAll("card", "welcome-card");
        welcomeCard.getChildren().addAll(
                new Label("Bienvenue dans votre espace de travail"),
                new Label("Retrouvez ici les outils essentiels pour suivre vos chantiers et vos équipes."),
                new Label("Sélectionnez un module dans le menu pour commencer."));
        welcomeCard.getChildren().get(0).getStyleClass().add("page-title");
        welcomeCard.getChildren().get(1).getStyleClass().add("muted-text");
        welcomeCard.getChildren().get(2).getStyleClass().add("accent-text");
        contentArea.getChildren().setAll(welcomeCard);
    }

    private void showPlaceholder(String module) {
        VBox placeholder = new VBox(12);
        placeholder.getStyleClass().addAll("card", "placeholder-card");
        Label title = new Label(module);
        title.getStyleClass().add("page-title");
        Label message = new Label("Module en cours de développement");
        message.getStyleClass().add("muted-text");
        placeholder.getChildren().addAll(title, message);
        contentArea.getChildren().setAll(placeholder);
    }

    private void showUsers() {
        roleNames.clear();
        VBox page = new VBox(16);
        page.getStyleClass().add("content-page");
        Label title = new Label("Gestion des utilisateurs");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Créer, consulter et mettre à jour les comptes de l'application.");
        subtitle.getStyleClass().add("muted-text");
        utilisateurTable = createUtilisateurTable();
        VBox.setVgrow(utilisateurTable, Priority.ALWAYS);

        VBox form = createUtilisateurForm();
        page.getChildren().addAll(title, subtitle, utilisateurTable, form);
        contentArea.getChildren().setAll(page);

        try {
            loadRoleOptions();
            refreshUtilisateurs();
            statusLabel.setText("Sélectionnez un utilisateur pour le modifier ou le supprimer.");
        } catch (SQLException e) {
            showDatabaseError("Chargement des utilisateurs impossible", e);
        }
    }

    private TableView<Utilisateur> createUtilisateurTable() {
        TableView<Utilisateur> table = new TableView<>();
        table.setPlaceholder(new Label("Aucun utilisateur enregistré."));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<Utilisateur, String> idColumn = new TableColumn<>("ID");
        idColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(Integer.toString(cell.getValue().getIdUser())));
        TableColumn<Utilisateur, String> nomColumn = new TableColumn<>("Nom");
        nomColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getNom()));
        TableColumn<Utilisateur, String> loginColumn = new TableColumn<>("Identifiant");
        loginColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getLogin()));
        TableColumn<Utilisateur, String> roleColumn = new TableColumn<>("Rôle");
        roleColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(roleNames.getOrDefault(cell.getValue().getIdRole(), "Inconnu")));
        TableColumn<Utilisateur, String> actifColumn = new TableColumn<>("Statut");
        actifColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().isActif() ? "Actif" : "Inactif"));
        table.getColumns().addAll(List.of(idColumn, nomColumn, loginColumn, roleColumn, actifColumn));
        table.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue != null) {
                populateForm(newValue);
            }
        });
        return table;
    }

    private VBox createUtilisateurForm() {
        VBox form = new VBox(12);
        form.getStyleClass().add("card");
        Label formTitle = new Label("Formulaire utilisateur");
        formTitle.getStyleClass().add("top-title");

        nomField = new TextField();
        nomField.setPromptText("Nom complet");
        loginField = new TextField();
        loginField.setPromptText("Identifiant de connexion");
        passwordField = new PasswordField();
        passwordField.setPromptText("Mot de passe (obligatoire à la création)");
        roleBox = new ComboBox<>();
        roleBox.setPromptText("Sélectionner un rôle");
        roleBox.setMaxWidth(Double.MAX_VALUE);
        actifCheckBox = new CheckBox("Compte actif");
        actifCheckBox.setSelected(true);

        GridPane fields = new GridPane();
        fields.getStyleClass().add("form-grid");
        ColumnConstraints firstColumn = new ColumnConstraints();
        firstColumn.setPercentWidth(50);
        firstColumn.setHgrow(Priority.ALWAYS);
        ColumnConstraints secondColumn = new ColumnConstraints();
        secondColumn.setPercentWidth(50);
        secondColumn.setHgrow(Priority.ALWAYS);
        fields.getColumnConstraints().addAll(firstColumn, secondColumn);
        fields.add(fieldGroup("Nom complet", nomField), 0, 0);
        fields.add(fieldGroup("Identifiant", loginField), 1, 0);
        fields.add(fieldGroup("Mot de passe", passwordField), 0, 1);
        fields.add(fieldGroup("Rôle", roleBox), 1, 1);
        fields.add(actifCheckBox, 0, 2);

        Button addButton = new Button("Ajouter");
        addButton.getStyleClass().add("primary-button");
        addButton.setOnAction(event -> addUtilisateur());
        Button updateButton = new Button("Enregistrer les modifications");
        updateButton.setOnAction(event -> updateUtilisateur());
        Button deleteButton = new Button("Supprimer");
        deleteButton.getStyleClass().add("danger-button");
        deleteButton.setOnAction(event -> deleteUtilisateur());
        Button clearButton = new Button("Effacer");
        clearButton.setOnAction(event -> clearForm());

        HBox actions = new HBox(10, addButton, updateButton, deleteButton, clearButton);
        actions.getStyleClass().add("form-actions");
        statusLabel = new Label();
        statusLabel.getStyleClass().add("status-message");
        statusLabel.setWrapText(true);
        form.getChildren().addAll(formTitle, fields, actions, statusLabel);
        return form;
    }

    private VBox fieldGroup(String labelText, Node field) {
        Label label = new Label(labelText);
        label.getStyleClass().add("field-label");
        VBox group = new VBox(6, label, field);
        GridPane.setHgrow(group, Priority.ALWAYS);
        return group;
    }

    private void loadRoleOptions() throws SQLException {
        String sql = "SELECT id_role, libelle FROM role ORDER BY libelle";
        List<RoleOption> roles = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                RoleOption role = new RoleOption(resultSet.getInt("id_role"), resultSet.getString("libelle"));
                roles.add(role);
                roleNames.put(role.id(), role.name());
            }
        }
        roleBox.setItems(FXCollections.observableArrayList(roles));
    }

    private void refreshUtilisateurs() throws SQLException {
        ObservableList<Utilisateur> utilisateurs =
                FXCollections.observableArrayList(utilisateurDAO.listerTous());
        utilisateurTable.setItems(utilisateurs);
    }

    private void addUtilisateur() {
        if (!validateForm(true)) {
            return;
        }
        Utilisateur utilisateur = formUtilisateur();
        try {
            utilisateurDAO.ajouter(utilisateur);
            refreshUtilisateurs();
            clearForm();
            statusLabel.setText("Utilisateur ajouté avec succès.");
        } catch (SQLException e) {
            showDatabaseError("Ajout de l'utilisateur impossible", e);
        }
    }

    private void updateUtilisateur() {
        if (selectedUtilisateur == null) {
            statusLabel.setText("Sélectionnez un utilisateur à modifier.");
            return;
        }
        if (!validateForm(false)) {
            return;
        }
        Utilisateur utilisateur = formUtilisateur();
        utilisateur.setIdUser(selectedUtilisateur.getIdUser());
        if (passwordField.getText().isEmpty()) {
            utilisateur.setMotDePasseHash(selectedUtilisateur.getMotDePasseHash());
        }
        try {
            if (utilisateurDAO.modifier(utilisateur)) {
                refreshUtilisateurs();
                clearForm();
                statusLabel.setText("Utilisateur mis à jour avec succès.");
            } else {
                statusLabel.setText("Aucun utilisateur correspondant n'a été modifié.");
            }
        } catch (SQLException e) {
            showDatabaseError("Modification de l'utilisateur impossible", e);
        }
    }

    private void deleteUtilisateur() {
        if (selectedUtilisateur == null) {
            statusLabel.setText("Sélectionnez un utilisateur à supprimer.");
            return;
        }
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Supprimer l'utilisateur");
        confirmation.setHeaderText("Confirmer la suppression");
        confirmation.setContentText("Voulez-vous supprimer le compte « " + selectedUtilisateur.getLogin() + " » ?");
        Optional<ButtonType> answer = confirmation.showAndWait();
        if (answer.isEmpty() || answer.get() != ButtonType.OK) {
            return;
        }
        try {
            if (utilisateurDAO.supprimer(selectedUtilisateur.getIdUser())) {
                refreshUtilisateurs();
                clearForm();
                statusLabel.setText("Utilisateur supprimé avec succès.");
            } else {
                statusLabel.setText("Aucun utilisateur correspondant n'a été supprimé.");
            }
        } catch (SQLException e) {
            showDatabaseError("Suppression de l'utilisateur impossible", e);
        }
    }

    private boolean validateForm(boolean passwordRequired) {
        if (nomField.getText().isBlank() || loginField.getText().isBlank()) {
            statusLabel.setText("Le nom et l'identifiant sont obligatoires.");
            return false;
        }
        if (passwordRequired && passwordField.getText().isBlank()) {
            statusLabel.setText("Le mot de passe est obligatoire pour créer un compte.");
            return false;
        }
        if (roleBox.getValue() == null) {
            statusLabel.setText("Veuillez sélectionner un rôle.");
            return false;
        }
        return true;
    }

    private Utilisateur formUtilisateur() {
        RoleOption role = roleBox.getValue();
        return new Utilisateur(
                nomField.getText().trim(),
                loginField.getText().trim(),
                passwordField.getText(),
                role.id(),
                actifCheckBox.isSelected());
    }

    private void populateForm(Utilisateur utilisateur) {
        selectedUtilisateur = utilisateur;
        nomField.setText(utilisateur.getNom());
        loginField.setText(utilisateur.getLogin());
        passwordField.clear();
        actifCheckBox.setSelected(utilisateur.isActif());
        roleBox.getItems().stream()
                .filter(role -> role.id() == utilisateur.getIdRole())
                .findFirst()
                .ifPresent(roleBox::setValue);
        statusLabel.setText("Mot de passe inchangé si le champ reste vide.");
    }

    private void clearForm() {
        selectedUtilisateur = null;
        utilisateurTable.getSelectionModel().clearSelection();
        nomField.clear();
        loginField.clear();
        passwordField.clear();
        roleBox.getSelectionModel().clearSelection();
        actifCheckBox.setSelected(true);
    }

    private String findRoleName(int idRole) throws SQLException {
        String sql = "SELECT libelle FROM role WHERE id_role = ?";
        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idRole);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getString("libelle") : "Rôle inconnu";
            }
        }
    }

    private void showDatabaseError(String action, SQLException exception) {
        statusLabel.setText(action + " : " + exception.getMessage());
    }

    private record RoleOption(int id, String name) {
        @Override
        public String toString() {
            return name;
        }
    }
}
