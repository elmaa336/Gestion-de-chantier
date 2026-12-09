
package com.chantier.controller;

import com.chantier.MainApp;
import com.chantier.dao.UtilisateurDAO;
import com.chantier.model.Utilisateur;
import com.chantier.util.DatabaseConnection;
import com.chantier.util.SessionManager;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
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
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public class MainController {

    @FXML
    private Label userInfoLabel;

    @FXML
    private Label pageBreadcrumbLabel;

    @FXML
    private VBox sidebarNav;

    @FXML
    private StackPane contentArea;

    private final UtilisateurDAO utilisateurDAO = new UtilisateurDAO();

    private final Map<Integer, String> roleNames = new HashMap<>();

    private final ObservableList<Utilisateur> utilisateurs =
            FXCollections.observableArrayList();

    private TableView<Utilisateur> utilisateurTable;
    private FilteredList<Utilisateur> filteredUtilisateurs;
    private TextField searchField;
    private ComboBox<String> statusFilter;
    private TextField nomField;
    private TextField loginField;
    private PasswordField passwordField;
    private ComboBox<RoleOption> roleBox;
    private CheckBox actifCheckBox;
    private Label formModeLabel;
    private Label statusLabel;
    private Button saveButton;
    private Button deleteButton;
    private Utilisateur selectedUtilisateur;
    private Utilisateur sessionUtilisateur;
    private String sessionRole = "Rôle inconnu";

    @FXML
    private void initialize() {

        sessionUtilisateur = SessionManager.getUtilisateur();

        if (sessionUtilisateur == null) {
            userInfoLabel.setText("Session non authentifiée");
        } else {
            try {
                sessionRole = findRoleName(
                        sessionUtilisateur.getIdRole()
                );
            } catch (SQLException e) {
                sessionRole = "Rôle indisponible";
                userInfoLabel.setText(
                        sessionUtilisateur.getNom()
                                + " · Rôle indisponible : "
                                + e.getMessage()
                );
            }

            if (!"Rôle indisponible".equals(sessionRole)) {
                userInfoLabel.setText(
                        sessionUtilisateur.getNom()
                                + " · " + sessionRole
                );
            }
        }

        showDashboard();
    }

    @FXML
    private void handleNavigation(ActionEvent event) {

        Button button = (Button) event.getSource();

        navigateTo(
                String.valueOf(button.getUserData())
        );
    }

    @FXML
    private void handleLogout() {

        SessionManager.clear();

        try {
            MainApp.showLoginView();
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Unable to return to the login view.", e
            );
        }
    }

    private void navigateTo(String route) {

        setActiveNavigation(route);

        pageBreadcrumbLabel.setText(
                breadcrumbFor(route)
        );

        switch (route) {
            case "dashboard" -> showDashboard();
            case "users" -> showUtilisateurs();
            case "chantiers" -> showPlaceholder("Chantiers");
            case "ouvriers" -> showOuvriers();
            case "pointages" -> showPointages();
            case "statistics" -> showStatistics();
            case "materiaux" -> showPlaceholder("Matériel & Stocks");
            case "depenses" -> showPlaceholder("Dépenses");
            default -> showPlaceholder(route);
        }
    }

    private void showOuvriers() {

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com/chantier/view/fxml/OuvrierView.fxml"
                    )
            );

            Parent view = loader.load();

            contentArea.getChildren().setAll(view);

        } catch (IOException | RuntimeException e) {

            e.printStackTrace();

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Erreur");
            alert.setHeaderText(
                    "Impossible d'ouvrir Gestion des ouvriers"
            );
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }

    // Gestion des pointages
    private void showPointages() {

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com/chantier/view/fxml/PointageView.fxml"
                    )
            );

            Parent view = loader.load();

            contentArea.getChildren().setAll(view);

        } catch (IOException | RuntimeException e) {

            e.printStackTrace();

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Erreur");
            alert.setHeaderText(
                    "Impossible d'ouvrir Gestion des pointages"
            );
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }

    private void showStatistics() {

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com/chantier/view/fxml/StatisticsView.fxml"
                    )
            );

            Parent view = loader.load();

            contentArea.getChildren().setAll(view);

        } catch (IOException | RuntimeException e) {

            e.printStackTrace();

            showPlaceholder(
                    "Erreur lors du chargement des statistiques"
            );
        }
    }

    private void setActiveNavigation(String route) {

        for (Node node : sidebarNav.getChildren()) {

            if (node instanceof Button button) {

                button.getStyleClass().remove("nav-item-active");

                if (route.equals(button.getUserData())) {
                    button.getStyleClass().add("nav-item-active");
                }
            }
        }
    }

    private String breadcrumbFor(String route) {

        return switch (route) {
            case "users" -> "Administration / Utilisateurs";
            case "chantiers" -> "Opérations / Chantiers";
            case "ouvriers" -> "Équipes / Personnel & Ouvriers";
            case "pointages" -> "Équipes / Pointages";
            case "materiaux" -> "Ressources / Matériel & Stocks";
            case "depenses" -> "Finances / Dépenses";
            case "statistics" -> "Analyse / Statistiques";
            default -> "Tableau de bord";
        };
    }

    // =========================================================
    // DASHBOARD
    // =========================================================

    private void showDashboard() {

        VBox page = new VBox(24);
        page.getStyleClass().add("dashboard-page");

        // En-tête du Dashboard
        VBox greeting = new VBox(8);

        Label title = new Label(
                "Bonjour, " + (sessionUtilisateur == null
                        ? "utilisateur"
                        : sessionUtilisateur.getNom())
        );

        title.getStyleClass().add("page-title");

        Label subtitle = new Label(
                "Voici un aperçu de votre espace de gestion."
        );

        subtitle.getStyleClass().add("page-subtitle");

        greeting.getChildren().addAll(title, subtitle);

        // Statistiques des utilisateurs
        HBox metrics = new HBox(16);
        metrics.getStyleClass().add("dashboard-metrics");

        String activeUsers = "—";
        String inactiveUsers = "—";
        String totalUsers = "—";
        String loadError = null;

        try {

            List<Utilisateur> allUsers =
                    utilisateurDAO.listerTous();

            long activeCount = allUsers.stream()
                    .filter(Utilisateur::isActif)
                    .count();

            activeUsers = Long.toString(activeCount);

            inactiveUsers = Long.toString(
                    allUsers.size() - activeCount
            );

            totalUsers = Integer.toString(allUsers.size());

        } catch (SQLException e) {

            loadError =
                    "Chargement des utilisateurs impossible : "
                            + e.getMessage();
        }

        metrics.getChildren().addAll(
                metricCard(
                        "Comptes actifs",
                        activeUsers,
                        "Autorisés à se connecter",
                        "metric-amber",
                        "A"
                ),
                metricCard(
                        "Comptes inactifs",
                        inactiveUsers,
                        "Accès désactivé",
                        "metric-red",
                        "I"
                ),
                metricCard(
                        "Total utilisateurs",
                        totalUsers,
                        "Comptes enregistrés",
                        "metric-blue",
                        "U"
                )
        );

        // Accès rapides
        VBox quickActionsSection = new VBox(14);

        Label quickTitle = new Label("Accès rapides");
        quickTitle.getStyleClass().add("section-title");

        Label quickSubtitle = new Label(
                "Accédez rapidement aux différents modules."
        );
        quickSubtitle.getStyleClass().add("page-subtitle");

        quickActionsSection.getChildren().addAll(
                quickTitle,
                quickSubtitle
        );

        HBox quickActions = new HBox(14);
        quickActions.getStyleClass().add("quick-actions-row");

        quickActions.getChildren().addAll(
                quickActionCard(
                        "Utilisateurs",
                        "Administration des comptes",
                        "action-amber",
                        "U",
                        "users"
                ),
                quickActionCard(
                        "Personnel & Ouvriers",
                        "Gestion de la main-d'œuvre",
                        "action-blue",
                        "P",
                        "ouvriers"
                ),
                quickActionCard(
                        "Pointages",
                        "Suivi des présences",
                        "action-green",
                        "P",
                        "pointages"
                ),
                quickActionCard(
                        "Statistiques",
                        "Visualisation des données",
                        "action-purple",
                        "S",
                        "statistics"
                )
        );

        // Modules en attente
        HBox pendingModules = new HBox(14);
        pendingModules.getStyleClass().add("quick-actions-row");

        pendingModules.getChildren().addAll(
                quickActionCard(
                        "Chantiers",
                        "Module en attente d'intégration",
                        "action-amber",
                        "C",
                        "chantiers"
                ),
                quickActionCard(
                        "Matériel & Stocks",
                        "Module en attente d'intégration",
                        "action-blue",
                        "M",
                        "materiaux"
                ),
                quickActionCard(
                        "Dépenses",
                        "Module en attente d'intégration",
                        "action-green",
                        "D",
                        "depenses"
                )
        );

        quickActionsSection.getChildren().addAll(
                quickActions,
                pendingModules
        );

        // Panel d'information
        VBox informationPanel = new VBox(12);
        informationPanel.getStyleClass().addAll(
                "dashboard-panel",
                "projects-panel"
        );

        Label informationTitle = new Label("État des modules");
        informationTitle.getStyleClass().add("section-title");

        Label informationText = new Label(
                "Les modules Personnel & Ouvriers, Pointages et "
                        + "Statistiques sont accessibles. "
                        + "Les autres modules seront disponibles "
                        + "après leur intégration."
        );

        informationText.setWrapText(true);
        informationText.getStyleClass().add("page-subtitle");

        informationPanel.getChildren().addAll(
                informationTitle,
                informationText
        );

        page.getChildren().addAll(
                greeting,
                metrics,
                quickActionsSection,
                informationPanel
        );

        if (loadError != null) {

            Label error = new Label(loadError);

            error.getStyleClass().addAll(
                    "inline-feedback",
                    "feedback-danger"
            );

            page.getChildren().add(2, error);
        }

        contentArea.getChildren().setAll(page);
    }

    // =========================================================
    // DASHBOARD METRIC CARD
    // =========================================================

    private VBox metricCard(
            String title,
            String value,
            String description,
            String colorStyle,
            String iconText
    ) {

        VBox card = new VBox(12);
        card.getStyleClass().addAll(
                "metric-card",
                colorStyle
        );

        HBox top = new HBox(10);

        Label icon = new Label(iconText);
        icon.getStyleClass().add("metric-icon");

        Label heading = new Label(title);
        heading.getStyleClass().add("metric-title");

        top.getChildren().addAll(icon, heading);

        Label number = new Label(value);
        number.getStyleClass().add("metric-value");

        Label note = new Label(description);
        note.getStyleClass().add("metric-note");

        card.getChildren().addAll(
                top,
                number,
                note
        );

        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);

        return card;
    }

    // =========================================================
    // QUICK ACTION CARD
    // =========================================================

    private VBox quickActionCard(
            String title,
            String description,
            String colorStyle,
            String iconText,
            String route
    ) {

        VBox card = new VBox(12);
        card.getStyleClass().add("quick-action-card");

        HBox top = new HBox(12);

        Label icon = new Label(iconText);
        icon.getStyleClass().addAll(
                "quick-action-icon",
                colorStyle
        );

        VBox text = new VBox(5);

        Label name = new Label(title);
        name.getStyleClass().add("quick-action-title");

        Label note = new Label(description);
        note.getStyleClass().add("quick-action-note");
        note.setWrapText(true);

        text.getChildren().addAll(name, note);

        HBox.setHgrow(text, Priority.ALWAYS);

        top.getChildren().addAll(icon, text);

        Button openButton = new Button("Ouvrir");
        openButton.getStyleClass().add("btn-secondary");
        openButton.setMaxWidth(Double.MAX_VALUE);

        openButton.setOnAction(
                event -> navigateTo(route)
        );

        card.getChildren().addAll(
                top,
                openButton
        );

        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);

        return card;
    }

    // =========================================================
    // PLACEHOLDER
    // =========================================================

    private void showPlaceholder(String module) {

        VBox page = new VBox(8);
        page.getStyleClass().add("placeholder-page");

        Label title = new Label(module);
        title.getStyleClass().add("page-title");

        Label message = new Label(
                "Module en attente d'intégration"
        );

        message.getStyleClass().add("page-subtitle");

        page.getChildren().addAll(title, message);

        contentArea.getChildren().setAll(page);
    }

    // =========================================================
    // GESTION DES UTILISATEURS
    // =========================================================

    private void showUtilisateurs() {

        roleNames.clear();

        HBox workspace = new HBox(16);
        workspace.getStyleClass().add("user-workspace");

        VBox listPanel = createUtilisateurListPanel();
        VBox editorPanel = createUtilisateurEditor();

        editorPanel.prefWidthProperty().bind(
                contentArea.widthProperty()
                        .subtract(48)
                        .multiply(0.35)
        );

        editorPanel.minWidthProperty().set(260);

        HBox.setHgrow(listPanel, Priority.ALWAYS);
        listPanel.setMaxWidth(Double.MAX_VALUE);

        workspace.getChildren().addAll(
                listPanel,
                editorPanel
        );

        contentArea.getChildren().setAll(workspace);

        try {

            loadRoleOptions();
            refreshUtilisateurs();

            setInformationalFeedback(
                    "Sélectionnez un compte ou créez-en un."
            );

        } catch (SQLException e) {

            showDatabaseError(
                    "Chargement des utilisateurs impossible",
                    e
            );
        }
    }

    private VBox createUtilisateurListPanel() {

        VBox panel = new VBox(16);

        panel.getStyleClass().addAll(
                "panel",
                "user-list-panel"
        );

        HBox heading = new HBox(8);
        heading.getStyleClass().add("panel-heading");

        Label title = new Label("Utilisateurs");
        title.getStyleClass().add("section-title");

        HBox.setHgrow(title, Priority.ALWAYS);

        Label count = new Label("Comptes");
        count.getStyleClass().add("quiet-badge");

        heading.getChildren().addAll(title, count);

        HBox filters = new HBox(8);
        filters.getStyleClass().add("user-filters");

        searchField = new TextField();
        searchField.setPromptText(
                "Rechercher par nom, identifiant ou rôle"
        );
        searchField.getStyleClass().add("form-input");

        HBox.setHgrow(searchField, Priority.ALWAYS);

        statusFilter = new ComboBox<>(
                FXCollections.observableArrayList(
                        "Tous",
                        "Actifs",
                        "Inactifs"
                )
        );

        statusFilter.setValue("Tous");
        statusFilter.getStyleClass().add("form-input");
        statusFilter.setPrefWidth(112);

        filters.getChildren().addAll(
                searchField,
                statusFilter
        );

        utilisateurTable = createUtilisateurTable();

        VBox.setVgrow(utilisateurTable, Priority.ALWAYS);

        filteredUtilisateurs = new FilteredList<>(
                utilisateurs,
                utilisateur -> true
        );

        SortedList<Utilisateur> sortedUtilisateurs =
                new SortedList<>(filteredUtilisateurs);

        sortedUtilisateurs.comparatorProperty().bind(
                utilisateurTable.comparatorProperty()
        );

        utilisateurTable.setItems(sortedUtilisateurs);

        searchField.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        updateUserFilter()
        );

        statusFilter.valueProperty().addListener(
                (observable, oldValue, newValue) ->
                        updateUserFilter()
        );

        panel.getChildren().addAll(
                heading,
                filters,
                utilisateurTable
        );

        return panel;
    }

    private TableView<Utilisateur> createUtilisateurTable() {

        TableView<Utilisateur> table = new TableView<>();

        table.getStyleClass().add("data-table");

        table.setPlaceholder(
                new Label("Aucun utilisateur trouvé.")
        );

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        table.setFixedCellSize(40);

        TableColumn<Utilisateur, String> nameColumn =
                new TableColumn<>("NOM");

        nameColumn.setCellValueFactory(
                cell -> new ReadOnlyStringWrapper(
                        cell.getValue().getNom()
                )
        );

        TableColumn<Utilisateur, String> loginColumn =
                new TableColumn<>("IDENTIFIANT");

        loginColumn.setCellValueFactory(
                cell -> new ReadOnlyStringWrapper(
                        cell.getValue().getLogin()
                )
        );

        TableColumn<Utilisateur, String> roleColumn =
                new TableColumn<>("RÔLE");

        roleColumn.setCellValueFactory(
                cell -> new ReadOnlyStringWrapper(
                        roleNames.getOrDefault(
                                cell.getValue().getIdRole(),
                                "Inconnu"
                        )
                )
        );

        TableColumn<Utilisateur, String> statusColumn =
                new TableColumn<>("STATUT");

        statusColumn.setCellValueFactory(
                cell -> new ReadOnlyStringWrapper(
                        cell.getValue().isActif()
                                ? "Actif"
                                : "Inactif"
                )
        );

        statusColumn.setCellFactory(column -> new TableCell<>() {

            private final Label statusPill = new Label();

            @Override
            protected void updateItem(String status, boolean empty) {

                super.updateItem(status, empty);

                if (empty || status == null) {
                    setGraphic(null);
                } else {

                    statusPill.setText(status);

                    statusPill.getStyleClass().setAll(
                            "status-pill",
                            "Actif".equals(status)
                                    ? "status-active"
                                    : "status-inactive"
                    );

                    setGraphic(statusPill);
                }
            }
        });

        nameColumn.setPrefWidth(145);
        loginColumn.setPrefWidth(120);
        roleColumn.setPrefWidth(120);
        statusColumn.setPrefWidth(88);

        table.getColumns().addAll(
                List.of(
                        nameColumn,
                        loginColumn,
                        roleColumn,
                        statusColumn
                )
        );

        table.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {

                    if (newValue != null) {
                        populateForm(newValue);
                    }
                });

        return table;
    }

    private VBox createUtilisateurEditor() {

        VBox editor = new VBox(16);

        editor.getStyleClass().addAll(
                "panel",
                "user-editor-panel"
        );

        HBox heading = new HBox(8);
        heading.getStyleClass().add("panel-heading");

        formModeLabel = new Label("Nouvel utilisateur");
        formModeLabel.getStyleClass().add("section-title");

        HBox.setHgrow(formModeLabel, Priority.ALWAYS);

        Button clearButton = new Button("Effacer");
        clearButton.getStyleClass().add("btn-secondary");
        clearButton.setOnAction(event -> clearForm());

        heading.getChildren().addAll(
                formModeLabel,
                clearButton
        );

        nomField = textInput("Nom complet");
        loginField = textInput("Identifiant de connexion");

        passwordField = new PasswordField();
        passwordField.setPromptText("Obligatoire à la création");
        passwordField.getStyleClass().add("form-input");

        roleBox = new ComboBox<>();
        roleBox.setPromptText("Sélectionner un rôle");
        roleBox.getStyleClass().add("form-input");
        roleBox.setMaxWidth(Double.MAX_VALUE);

        actifCheckBox = new CheckBox("Compte actif");
        actifCheckBox.setSelected(true);

        VBox fields = new VBox(
                16,
                fieldGroup("Nom complet", nomField),
                fieldGroup("Identifiant", loginField),
                fieldGroup("Mot de passe", passwordField),
                fieldGroup("Rôle", roleBox),
                actifCheckBox
        );

        fields.getStyleClass().add("editor-fields");

        saveButton = new Button("Créer");
        saveButton.getStyleClass().add("btn-primary");
        saveButton.setMaxWidth(Double.MAX_VALUE);
        saveButton.setOnAction(event -> saveUtilisateur());

        deleteButton = new Button("Supprimer");
        deleteButton.getStyleClass().add("btn-danger-ghost");
        deleteButton.setMaxWidth(Double.MAX_VALUE);
        deleteButton.setDisable(true);
        deleteButton.setOnAction(event -> deleteUtilisateur());

        HBox actions = new HBox(
                8,
                saveButton,
                deleteButton
        );

        HBox.setHgrow(saveButton, Priority.ALWAYS);
        HBox.setHgrow(deleteButton, Priority.ALWAYS);

        statusLabel = new Label();
        statusLabel.setWrapText(true);
        statusLabel.getStyleClass().add("inline-feedback");

        editor.getChildren().addAll(
                heading,
                fields,
                actions,
                statusLabel
        );

        return editor;
    }

    private TextField textInput(String prompt) {

        TextField field = new TextField();
        field.setPromptText(prompt);
        field.getStyleClass().add("form-input");

        return field;
    }

    private VBox fieldGroup(String labelText, Node field) {

        Label label = new Label(labelText);
        label.getStyleClass().add("field-label");

        VBox group = new VBox(8, label, field);
        group.getStyleClass().add("field-group");

        return group;
    }

    private void loadRoleOptions() throws SQLException {

        String sql =
                "SELECT id_role, libelle FROM role ORDER BY libelle";

        List<RoleOption> roles = new ArrayList<>();

        try (
                Connection connection =
                        DatabaseConnection.getInstance().getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql);

                ResultSet resultSet = statement.executeQuery()
        ) {

            while (resultSet.next()) {

                RoleOption role = new RoleOption(
                        resultSet.getInt("id_role"),
                        resultSet.getString("libelle")
                );

                roles.add(role);
                roleNames.put(role.id(), role.name());
            }
        }

        roleBox.setItems(
                FXCollections.observableArrayList(roles)
        );
    }

    private void refreshUtilisateurs() throws SQLException {

        utilisateurs.setAll(
                utilisateurDAO.listerTous()
        );

        updateUserFilter();
    }

    private void updateUserFilter() {

        if (
                filteredUtilisateurs == null
                        || searchField == null
                        || statusFilter == null
        ) {
            return;
        }

        String query = searchField.getText()
                .trim()
                .toLowerCase(Locale.ROOT);

        String status = statusFilter.getValue();

        filteredUtilisateurs.setPredicate(utilisateur -> {

            boolean matchesStatus =
                    "Actifs".equals(status)
                            ? utilisateur.isActif()
                            : !"Inactifs".equals(status)
                            || !utilisateur.isActif();

            String role = roleNames.getOrDefault(
                    utilisateur.getIdRole(),
                    "Inconnu"
            ).toLowerCase(Locale.ROOT);

            boolean matchesQuery =
                    query.isEmpty()
                            || utilisateur.getNom()
                            .toLowerCase(Locale.ROOT)
                            .contains(query)
                            || utilisateur.getLogin()
                            .toLowerCase(Locale.ROOT)
                            .contains(query)
                            || role.contains(query);

            return matchesStatus && matchesQuery;
        });
    }

    private void saveUtilisateur() {

        boolean creating = selectedUtilisateur == null;

        if (!validateForm(creating)) {
            return;
        }

        Utilisateur utilisateur = formUtilisateur();

        try {

            if (creating) {

                utilisateurDAO.ajouter(utilisateur);

                refreshUtilisateurs();
                clearForm();

                setFormFeedback("Utilisateur créé.", true);

            } else {

                utilisateur.setIdUser(
                        selectedUtilisateur.getIdUser()
                );

                if (passwordField.getText().isEmpty()) {
                    utilisateur.setMotDePasseHash(
                            selectedUtilisateur.getMotDePasseHash()
                    );
                }

                if (utilisateurDAO.modifier(utilisateur)) {

                    refreshUtilisateurs();
                    clearForm();

                    setFormFeedback(
                            "Modifications enregistrées.",
                            true
                    );

                } else {

                    setFormFeedback(
                            "Aucun utilisateur correspondant n'a été modifié.",
                            false
                    );
                }
            }

        } catch (SQLException e) {

            showDatabaseError(
                    creating
                            ? "Création de l'utilisateur impossible"
                            : "Modification de l'utilisateur impossible",
                    e
            );
        }
    }

    private void deleteUtilisateur() {

        if (selectedUtilisateur == null) {

            setFormFeedback(
                    "Sélectionnez un utilisateur à supprimer.",
                    false
            );

            return;
        }

        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION
        );

        confirmation.setTitle("Supprimer l'utilisateur");
        confirmation.setHeaderText("Confirmer la suppression");

        confirmation.setContentText(
                "Supprimer le compte « "
                        + selectedUtilisateur.getLogin()
                        + " » ?"
        );

        Optional<ButtonType> answer =
                confirmation.showAndWait();

        if (
                answer.isEmpty()
                        || answer.get() != ButtonType.OK
        ) {
            return;
        }

        try {

            if (
                    utilisateurDAO.supprimer(
                            selectedUtilisateur.getIdUser()
                    )
            ) {

                refreshUtilisateurs();
                clearForm();

                setFormFeedback("Utilisateur supprimé.", true);

            } else {

                setFormFeedback(
                        "Aucun utilisateur correspondant n'a été supprimé.",
                        false
                );
            }

        } catch (SQLException e) {

            showDatabaseError(
                    "Suppression de l'utilisateur impossible",
                    e
            );
        }
    }

    private boolean validateForm(boolean passwordRequired) {

        if (
                nomField.getText().isBlank()
                        || loginField.getText().isBlank()
        ) {

            setFormFeedback(
                    "Le nom et l'identifiant sont obligatoires.",
                    false
            );

            return false;
        }

        if (
                passwordRequired
                        && passwordField.getText().isBlank()
        ) {

            setFormFeedback(
                    "Le mot de passe est obligatoire pour créer un compte.",
                    false
            );

            return false;
        }

        if (roleBox.getValue() == null) {

            setFormFeedback(
                    "Veuillez sélectionner un rôle.",
                    false
            );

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
                actifCheckBox.isSelected()
        );
    }

    private void populateForm(Utilisateur utilisateur) {

        selectedUtilisateur = utilisateur;

        formModeLabel.setText("Modifier l'utilisateur");
        saveButton.setText("Enregistrer");
        deleteButton.setDisable(false);

        nomField.setText(utilisateur.getNom());
        loginField.setText(utilisateur.getLogin());

        passwordField.clear();
        passwordField.setPromptText(
                "Laisser vide pour conserver"
        );

        actifCheckBox.setSelected(
                utilisateur.isActif()
        );

        roleBox.getItems().stream()
                .filter(
                        role -> role.id()
                                == utilisateur.getIdRole()
                )
                .findFirst()
                .ifPresent(roleBox::setValue);

        setInformationalFeedback(
                "Mot de passe inchangé si le champ reste vide."
        );
    }

    private void clearForm() {

        selectedUtilisateur = null;

        if (utilisateurTable != null) {
            utilisateurTable.getSelectionModel().clearSelection();
        }

        nomField.clear();
        loginField.clear();
        passwordField.clear();

        passwordField.setPromptText(
                "Obligatoire à la création"
        );

        roleBox.getSelectionModel().clearSelection();
        actifCheckBox.setSelected(true);

        formModeLabel.setText("Nouvel utilisateur");
        saveButton.setText("Créer");
        deleteButton.setDisable(true);

        setFormFeedback("", false);
    }

    private void setFormFeedback(
            String message,
            boolean success
    ) {

        if (statusLabel == null) {
            return;
        }

        statusLabel.setText(message);

        statusLabel.getStyleClass().removeAll(
                "feedback-success",
                "feedback-danger",
                "feedback-info"
        );

        if (!message.isEmpty()) {

            statusLabel.getStyleClass().add(
                    success
                            ? "feedback-success"
                            : "feedback-danger"
            );
        }
    }

    private void setInformationalFeedback(String message) {

        if (statusLabel == null) {
            return;
        }

        statusLabel.setText(message);

        statusLabel.getStyleClass().removeAll(
                "feedback-success",
                "feedback-danger",
                "feedback-info"
        );

        if (!message.isEmpty()) {
            statusLabel.getStyleClass().add("feedback-info");
        }
    }

    private String findRoleName(int idRole)
            throws SQLException {

        String sql =
                "SELECT libelle FROM role WHERE id_role = ?";

        try (
                Connection connection =
                        DatabaseConnection.getInstance().getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(1, idRole);

            try (
                    ResultSet resultSet =
                            statement.executeQuery()
            ) {

                return resultSet.next()
                        ? resultSet.getString("libelle")
                        : "Rôle inconnu";
            }
        }
    }

    private void showDatabaseError(
            String action,
            SQLException exception
    ) {

        setFormFeedback(
                action + " : " + exception.getMessage(),
                false
        );
    }

    private record RoleOption(int id, String name) {

        @Override
        public String toString() {
            return name;
        }
    }
}
