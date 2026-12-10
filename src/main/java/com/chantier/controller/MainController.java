package com.chantier.controller;

import com.chantier.MainApp;
import com.chantier.model.Chantier;
import com.chantier.model.Ouvrier;
import com.chantier.model.Utilisateur;
import com.chantier.service.DashboardService;
import com.chantier.service.StatistiquesService;
import com.chantier.service.UtilisateurService;
import com.chantier.service.dto.TableauBordStatistiques;
import com.chantier.util.BusEvenementsDonnees;
import com.chantier.util.DatabaseException;
import com.chantier.util.UserSession;
import com.chantier.stock.view.StockView;
import com.chantier.stock.view.MaterielView;
import com.chantier.stock.view.DepensesView;
import com.chantier.stock.view.Ui;
import com.chantier.view.TableContextMenuSupport;
import com.chantier.view.ToastNotification;
import com.chantier.view.chart.BarreAvancementChantiers;
import com.chantier.view.chart.PieChartStatutsTaches;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.TranslateTransition;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.chart.BarChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.chart.PieChart;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;
import javafx.util.StringConverter;

import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

public class MainController {

    @FXML
    private Label userInfoLabel;

    @FXML
    private Label userAvatarLabel;

    @FXML
    private Label sidebarAvatarLabel;

    @FXML
    private Label sidebarProfileName;

    @FXML
    private Label sidebarProfileRole;

    @FXML
    private Label pageBreadcrumbLabel;

    @FXML
    private VBox sidebarNav;

    @FXML
    private Label administrationSectionLabel;

    @FXML
    private Button userNavigationButton;

    @FXML
    private StackPane contentArea;

    private final UtilisateurService utilisateurService = new UtilisateurService();

    private final DashboardService dashboardService = new DashboardService();

    // ——— Itération 3 : statistiques et graphiques du tableau de bord ———

    private final StatistiquesService statistiquesService = new StatistiquesService();

    /** Conteneurs des deux graphiques, reconstruits à chaque affichage du tableau de bord. */
    private VBox conteneurBarresAvancement;
    private VBox conteneurCamembertStatuts;

    /**
     * Écouteur du bus d'événements : rafraîchit les graphiques après toute
     * modification des données. Inerte si le tableau de bord n'est plus affiché
     * (conteneur détaché de la scène), ce qui neutralise les abonnements des
     * instances de contrôleurs précédentes.
     */
    private final java.util.function.Consumer<BusEvenementsDonnees.TypeEvenement>
            abonneGraphiques = typeEvenement -> rafraichirGraphiques();

    private final Map<Integer, String> roleNames = new HashMap<>();
    private final Map<Button, TranslateTransition> hoverTransitions = new HashMap<>();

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

        UserSession userSession = UserSession.getInstance();
        sessionUtilisateur = userSession.getUtilisateur();
        sessionRole = userSession.getRoleName() == null
                ? "Rôle inconnu"
                : userSession.getRoleName();

        if (sessionUtilisateur == null) {
            userInfoLabel.setText("Session non authentifiée");
        } else {
            userInfoLabel.setText(sessionUtilisateur.getNom() + " · " + sessionRole);
            sidebarProfileName.setText(sessionUtilisateur.getNom());
            sidebarProfileRole.setText(sessionRole);
            userAvatarLabel.setText(initialsFor(sessionUtilisateur.getNom()));
            sidebarAvatarLabel.setText(initialsFor(sessionUtilisateur.getNom()));
        }

        applyRoleBasedNavigation();
        // Itération 3 : rafraîchissement temps réel des graphiques du tableau de bord.
        BusEvenementsDonnees.getInstance().abonner(abonneGraphiques);

        configureNavigationMotion();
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

        UserSession.getInstance().clear();

        try {
            MainApp.showLoginView();
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Unable to return to the login view.", e
            );
        }
    }

    @FXML
    private void handleNewChantier() {
        navigateTo("chantiers");
    }

    @FXML
    private void handleNotifications() {
        try {
            long count = dashboardService.charger().criticalMaterials();
            ToastNotification.show(contentArea, count == 0
                    ? "Aucune alerte de stock critique."
                    : count + " article(s) ont atteint leur seuil minimum de stock.");
        } catch (DatabaseException | RuntimeException e) {
            showUserError("Notifications indisponibles", e.getMessage());
        }
    }

    private void navigateTo(String route) {
        if ("users".equals(route) && !UserSession.getInstance().isAdmin()) {
            showInfo("Accès refusé", "La gestion des utilisateurs est réservée aux administrateurs.");
            return;
        }

        applyRoleBasedNavigation();
        setActiveNavigation(route);

        pageBreadcrumbLabel.setText(
                breadcrumbFor(route)
        );

        switch (route) {
            case "dashboard" -> showDashboard();
            case "users" -> showUtilisateurs();
            case "chantiers" -> showChantiers();
            case "ouvriers" -> showOuvriers();
            case "pointages" -> showPointages();
            case "statistics" -> showStatistics();
            case "materiaux" -> showStockEtMateriel();
            case "depenses" -> showDepenses();
            case "budget" -> showBudget();
            case "rapports" -> showRapports();
            default -> showPlaceholder(route);
        }
    }

    /** Intègre les écrans Stock et Matériel dans l'application commune. */
    private void showStockEtMateriel() {
        Ui.installerStyles(contentArea.getScene());

        TabPane tabs = new TabPane();
        Tab stockTab = new Tab("Stock et mouvements", creerPageStock(new StockView()));
        Tab materielTab = new Tab("Matériel et affectations", creerPageStock(new MaterielView()));
        Tab budgetTab = new Tab("Budget et dépenses",creerPageStock(new DepensesView()));
        stockTab.setClosable(false);
        materielTab.setClosable(false);
        budgetTab.setClosable(false);
        tabs.getTabs().addAll(stockTab, materielTab, budgetTab);
        tabs.getSelectionModel().selectedItemProperty().addListener((observable, oldTab, newTab) -> {
            if (newTab != null && newTab.getContent() != null) {
                FadeTransition fade = new FadeTransition(Duration.millis(180), newTab.getContent());
                fade.setFromValue(0.9);
                fade.setToValue(1);
                fade.setInterpolator(Interpolator.EASE_OUT);
                fade.playFromStart();
            }
        });
        contentArea.getChildren().setAll(tabs);
    }

    private ScrollPane creerPageStock(Node page) {
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("stock-content-scroll");
        return scroll;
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
            Alert alert = new Alert(Alert.AlertType.ERROR);
            applyWorkspaceDialogTheme(alert);
            alert.setTitle("Erreur");
            alert.setHeaderText(
                    "Impossible d'ouvrir Gestion des ouvriers"
            );
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }
    private void showDepenses() {

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com/chantier/view/fxml/DepenseView.fxml"
                    )
            );
    
            Parent view = loader.load();
    
            contentArea.getChildren().setAll(view);
    
        
        } catch (IOException | RuntimeException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            applyWorkspaceDialogTheme(alert);
            alert.setTitle("Erreur");
            alert.setHeaderText("Impossible d'ouvrir Gestion des dépenses");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }
    private void showBudget() {
    try {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource(
                        "/com/chantier/view/fxml/BudgetView.fxml"
                )
        );

        Parent view = loader.load();
        contentArea.getChildren().setAll(view);

    } catch (IOException | RuntimeException e) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        applyWorkspaceDialogTheme(alert);
        alert.setTitle("Erreur");
        alert.setHeaderText("Impossible d'ouvrir le suivi budgétaire");
        alert.setContentText(e.getMessage());
        alert.showAndWait();
    }
}
    private void showChantiers() {

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com/chantier/view/fxml/ChantierView.fxml"
                    )
            );

            Parent view = loader.load();

            contentArea.getChildren().setAll(view);

        } catch (IOException | RuntimeException e) {

            Alert alert = new Alert(Alert.AlertType.ERROR);
            applyWorkspaceDialogTheme(alert);
            alert.setTitle("Erreur");
            alert.setHeaderText(
                    "Impossible d'ouvrir Gestion des chantiers"
            );
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }

    private void showRapports() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/com/chantier/view/fxml/RapportView.fxml"));
            Parent view = loader.load();
            contentArea.getChildren().setAll(view);
        } catch (IOException | RuntimeException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            applyWorkspaceDialogTheme(alert);
            alert.setTitle("Rapports");
            alert.setHeaderText("Impossible d'ouvrir la synthèse des chantiers");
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

            Alert alert = new Alert(Alert.AlertType.ERROR);
            applyWorkspaceDialogTheme(alert);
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
            Alert alert = new Alert(Alert.AlertType.ERROR);
            applyWorkspaceDialogTheme(alert);
            alert.setTitle("Statistiques");
            alert.setHeaderText("Impossible de charger les statistiques");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }

    private void setActiveNavigation(String route) {

        for (Node node : sidebarNav.getChildren()) {

            if (node instanceof Button button) {

                button.getStyleClass().remove("nav-item-active");

                if (route.equals(button.getUserData())) {
                    button.getStyleClass().add("nav-item-active");
                    animateHover(button, 0, 0);
                    FadeTransition fade = new FadeTransition(Duration.millis(160), button);
                    fade.setFromValue(0.9);
                    fade.setToValue(1);
                    fade.setInterpolator(Interpolator.EASE_OUT);
                    fade.playFromStart();
                }
            }
        }
    }

    private void configureNavigationMotion() {
        for (Node node : sidebarNav.getChildren()) {
            if (node instanceof Button button && button.getStyleClass().contains("nav-item")) {
                button.setOnMouseEntered(event -> {
                    if (!button.getStyleClass().contains("nav-item-active")) {
                        animateHover(button, 3, 0);
                    }
                });
                button.setOnMouseExited(event -> animateHover(button, 0, 0));
            }
        }
    }

    private void animateHover(Button button, double x, double y) {
        TranslateTransition transition = hoverTransitions.computeIfAbsent(button, target -> {
            TranslateTransition animation = new TranslateTransition(Duration.millis(140), target);
            animation.setInterpolator(Interpolator.EASE_OUT);
            return animation;
        });
        transition.stop();
        transition.setToX(x);
        transition.setToY(y);
        transition.playFromStart();
    }

    private String breadcrumbFor(String route) {

        return switch (route) {
            case "users" -> "Administration / Utilisateurs";
            case "chantiers" -> "Opérations / Chantiers";
            case "ouvriers" -> "Équipes / Personnel & Ouvriers";
            case "pointages" -> "Équipes / Pointages";
            case "materiaux" -> "Ressources / Matériel & Stocks";
            case "depenses" -> "Finances / Dépenses";
            case "rapports" -> "Finances / Rapports & Synthèse";
            case "statistics" -> "Analyse / Statistiques";
            default -> "Tableau de bord";
        };
    }

    // =========================================================
    // DASHBOARD
    // =========================================================

    private void showDashboard() {
        DashboardService.DashboardSnapshot data = null;
        String loadError = null;
        try {
            data = dashboardService.charger();
        } catch (DatabaseException | RuntimeException e) {
            loadError = "Les données du tableau de bord n'ont pas pu être chargées : " + e.getMessage();
        }

        VBox page = new VBox(20);
        page.getStyleClass().add("dashboard-page");
        page.setFillWidth(true);

        String name = sessionUtilisateur == null ? "Chef de chantier" : sessionUtilisateur.getNom();
        Label title = new Label("Bonjour, " + name);
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Connecté en tant que " + sessionRole + "  •  " +
                capitalizeFirst(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH))));
        subtitle.getStyleClass().add("page-subtitle");
        VBox greeting = new VBox(5, title, subtitle);

        if (loadError != null) {
            Label error = new Label(loadError);
            error.getStyleClass().addAll("inline-feedback", "feedback-danger");
            error.setWrapText(true);
            page.getChildren().add(error);
        }

        HBox metrics = new HBox(14);
        metrics.getStyleClass().add("dashboard-metrics");
        metrics.getChildren().addAll(
                metricCard("Chantiers actifs", data == null ? "—" : Long.toString(data.activeProjects()),
                        "En cours d'exécution", "M3 10.5 12 3l9 7.5M5 9.5V21h14V9.5", "metric-amber", null),
                metricCard("Ouvriers affectés", data == null ? "—" : Integer.toString(data.assignedWorkers()),
                        "Affectations actives aujourd'hui", "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2M9 11a4 4 0 1 0 0-8M22 21v-2a4 4 0 0 0-3-3.87", "metric-blue",
                        data == null ? null : presenceBadge(data)),
                budgetMetric(data),
                metricCard("Alertes matériel", data == null ? "—" : Long.toString(data.criticalMaterials()),
                        "Articles au seuil minimum", "M12 3 22 21H2L12 3zM12 9v5M12 17h.01", "metric-red",
                        data == null ? null : (data.criticalMaterials() > 0 ? "Stock à vérifier" : "Stock normal"))
        );

        HBox middle = new HBox(16);
        middle.getStyleClass().add("dashboard-middle");
        VBox projectPanel = buildProjectPanel(data);
        VBox expensePanel = buildExpensePanel(data);
        HBox.setHgrow(projectPanel, Priority.ALWAYS);
        projectPanel.setMaxWidth(Double.MAX_VALUE);
        expensePanel.setMinWidth(235);
        expensePanel.setPrefWidth(285);
        expensePanel.setMaxWidth(330);
        middle.getChildren().addAll(projectPanel, expensePanel);

        // Itération 3 : rangée analytique (BarChart + PieChart), chargée en asynchrone.
        HBox analytics = construireRangGraphiques();

        VBox actionsPanel = buildQuickActions(data);
        page.getChildren().addAll(greeting, metrics, analytics, middle, actionsPanel);

        ScrollPane scrollPane = new ScrollPane(page);
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("dashboard-scroll");
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        contentArea.getChildren().setAll(scrollPane);
    }

    // ——— Itération 3 : construction et chargement asynchrone des graphiques ———

    /**
     * Construit la rangée analytique du tableau de bord : une carte BarChart
     * (avancement à deux niveaux par chantier actif) et une carte PieChart
     * (répartition des tâches par statut). Le chargement des données est
     * déclenché immédiatement de façon asynchrone.
     */
    private HBox construireRangGraphiques() {
        HBox rang = new HBox(16);
        rang.getStyleClass().add("dashboard-analytics");

        conteneurBarresAvancement = construireCarteGraphique(
                "Avancement par chantier actif",
                "Taux global : moyenne des tâches par phase, puis moyenne des phases");
        conteneurCamembertStatuts = construireCarteGraphique(
                "Répartition des tâches par statut",
                "À faire, En cours, Terminée et En retard");

        HBox.setHgrow(conteneurBarresAvancement, Priority.ALWAYS);
        HBox.setHgrow(conteneurCamembertStatuts, Priority.ALWAYS);
        conteneurBarresAvancement.setMaxWidth(Double.MAX_VALUE);
        conteneurCamembertStatuts.setMaxWidth(Double.MAX_VALUE);

        rang.getChildren().addAll(conteneurBarresAvancement, conteneurCamembertStatuts);
        chargerGraphiquesAsynchronement();
        return rang;
    }

    /** Crée une carte (titre, sous-titre, zone de contenu) pour un graphique. */
    private VBox construireCarteGraphique(String titre, String sousTitre) {
        VBox carte = new VBox(6);
        carte.getStyleClass().addAll("panel", "dashboard-panel", "chart-card");

        Label titreLabel = new Label(titre);
        titreLabel.getStyleClass().add("section-title");
        Label sousTitreLabel = new Label(sousTitre);
        sousTitreLabel.getStyleClass().add("metric-note");
        sousTitreLabel.setWrapText(true);

        VBox contenu = new VBox();
        contenu.getStyleClass().add("chart-card-contenu");
        VBox.setVgrow(contenu, Priority.ALWAYS);

        carte.getChildren().addAll(titreLabel, sousTitreLabel, contenu);
        return carte;
    }

    /**
     * Charge les statistiques dans un {@link Task} exécuté hors du thread
     * d'application JavaFX : le SQL (agrégations MySQL) ne bloque jamais l'UI.
     * Les résultats sont appliqués sur le thread FX via les callbacks de la tâche.
     */
    private void chargerGraphiquesAsynchronement() {
        if (conteneurBarresAvancement == null || conteneurCamembertStatuts == null) {
            return;
        }

        // Indicateurs de progression pendant le chargement.
        ProgressIndicator indicateurBarres = new ProgressIndicator();
        indicateurBarres.setPrefSize(64, 64);
        ProgressIndicator indicateurCamembert = new ProgressIndicator();
        indicateurCamembert.setPrefSize(64, 64);
        conteneurBarresAvancement.getChildren().setAll(indicateurBarres);
        conteneurCamembertStatuts.getChildren().setAll(indicateurCamembert);

        Task<TableauBordStatistiques> tache = statistiquesService.chargerStatistiques();
        tache.setOnSucceeded(event -> afficherGraphiques(tache.getValue()));
        tache.setOnFailed(event -> afficherErreurGraphiques(tache.getException()));

        Thread worker = new Thread(tache, "chargement-statistiques-dashboard");
        worker.setDaemon(true);
        worker.start();
    }

    /** Applique les statistiques chargées aux deux conteneurs de graphiques. */
    private void afficherGraphiques(TableauBordStatistiques statistiques) {
        if (statistiques == null) {
            return;
        }

        // BarChart : taux d'avancement à deux niveaux par chantier actif.
        if (statistiques.avancementsParChantier().isEmpty()) {
            conteneurBarresAvancement.getChildren().setAll(
                    messageGraphiqueVide("Aucun chantier actif."));
        } else {
            BarChart<String, Number> barres =
                    BarreAvancementChantiers.construire(statistiques.avancementsParChantier());
            VBox.setVgrow(barres, Priority.ALWAYS);
            conteneurBarresAvancement.getChildren().setAll(barres);
        }

        // PieChart : répartition des tâches par statut.
        boolean aucuneTache = statistiques.repartitionParStatut().stream()
                .allMatch(repartition -> repartition.nombreTaches() == 0);
        if (aucuneTache) {
            conteneurCamembertStatuts.getChildren().setAll(
                    messageGraphiqueVide("Aucune tâche enregistrée."));
        } else {
            PieChart camembert = PieChartStatutsTaches.construire(
                    statistiques.repartitionParStatut());
            VBox.setVgrow(camembert, Priority.ALWAYS);
            conteneurCamembertStatuts.getChildren().setAll(camembert);
        }
    }

    /** Message affiché quand un graphique n'a aucune donnée à représenter. */
    private Label messageGraphiqueVide(String texte) {
        Label message = new Label(texte);
        message.getStyleClass().add("empty-dashboard-note");
        return message;
    }

    /** Remplace les deux graphiques par un message d'erreur lisible. */
    private void afficherErreurGraphiques(Throwable exception) {
        String detail = exception == null || exception.getMessage() == null
                ? "erreur inconnue"
                : exception.getMessage();

        Label erreurBarres = new Label("Graphiques indisponibles : " + detail);
        erreurBarres.getStyleClass().addAll("inline-feedback", "feedback-danger");
        erreurBarres.setWrapText(true);
        conteneurBarresAvancement.getChildren().setAll(erreurBarres);

        Label erreurCamembert = new Label("Graphiques indisponibles : " + detail);
        erreurCamembert.getStyleClass().addAll("inline-feedback", "feedback-danger");
        erreurCamembert.setWrapText(true);
        conteneurCamembertStatuts.getChildren().setAll(erreurCamembert);
    }

    /**
     * Rafraîchissement temps réel appelé par le bus d'événements après toute
     * modification en base. N'agit que si le tableau de bord est toujours
     * affiché (conteneurs rattachés à une scène), évitant tout travail inutile
     * et neutralisant les abonnements des contrôleurs précédemment détachés.
     */
    private void rafraichirGraphiques() {
        boolean tableauDeBordAffiche = conteneurBarresAvancement != null
                && conteneurCamembertStatuts != null
                && conteneurBarresAvancement.getScene() != null
                && conteneurCamembertStatuts.getScene() != null;
        if (tableauDeBordAffiche) {
            chargerGraphiquesAsynchronement();
        }
    }

    private VBox metricCard(String heading, String value, String note, String icon,
                            String colorStyle, String badgeText) {
        VBox card = new VBox(12);
        card.getStyleClass().add("metric-card");
        HBox top = new HBox(10);
        top.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        StackPane symbol = dashboardIcon(icon, "metric-icon", colorStyle);
        Label title = new Label(heading);
        title.getStyleClass().add("metric-heading");
        top.getChildren().addAll(symbol, title);
        Label number = new Label(value);
        number.getStyleClass().add("metric-value");
        Label description = new Label(note);
        description.getStyleClass().add("metric-note");
        card.getChildren().addAll(top, number);
        if (badgeText != null && !badgeText.isBlank()) {
            Label badge = new Label(badgeText);
            badge.getStyleClass().addAll("metric-badge", colorStyle.equals("metric-red") ? "badge-warning" : "badge-soft");
            card.getChildren().add(badge);
        }
        card.getChildren().add(description);
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private VBox budgetMetric(DashboardService.DashboardSnapshot data) {
        VBox card = new VBox(10);
        card.getStyleClass().add("metric-card");
        HBox top = new HBox(10);
        top.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        StackPane symbol = dashboardIcon("M3 6h18v15H3zM3 9h18M16 14h2", "metric-icon", "metric-green");
        Label heading = new Label("Budget consommé");
        heading.getStyleClass().add("metric-heading");
        top.getChildren().addAll(symbol, heading);

        BigDecimal spent = data == null || data.spent() == null ? BigDecimal.ZERO : data.spent();
        BigDecimal budget = data == null || data.budget() == null ? BigDecimal.ZERO : data.budget();
        double ratio = budget.signum() > 0 ? spent.doubleValue() / budget.doubleValue() : 0;
        double clamped = Math.max(0, Math.min(1, ratio));
        Label number = new Label(data == null ? "—" : formatMoney(spent));
        number.getStyleClass().add("metric-value");
        HBox progressLine = new HBox(8);
        progressLine.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        ProgressBar progress = new ProgressBar(clamped);
        progress.getStyleClass().add("budget-progress");
        progress.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(progress, Priority.ALWAYS);
        Label percent = new Label(data == null || budget.signum() <= 0 ? "—" : String.format(Locale.FRANCE, "%.0f%%", ratio * 100));
        percent.getStyleClass().add("metric-percent");
        progressLine.getChildren().addAll(progress, percent);
        Label note = new Label(data == null ? "Données indisponibles" : "Sur " + formatMoney(budget) + " alloués");
        note.getStyleClass().add("metric-note");
        card.getChildren().addAll(top, number, progressLine, note);
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private VBox buildProjectPanel(DashboardService.DashboardSnapshot data) {
        VBox panel = new VBox(14);
        panel.getStyleClass().addAll("panel", "dashboard-panel", "projects-panel");
        HBox header = new HBox(12);
        header.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        Label title = new Label("Suivi des chantiers en cours");
        title.getStyleClass().add("section-title");
        HBox.setHgrow(title, Priority.ALWAYS);
        TextField search = new TextField();
        search.setPromptText("Rechercher");
        search.getStyleClass().add("dashboard-search");
        search.setPrefWidth(170);
        ComboBox<String> filter = new ComboBox<>();
        filter.getItems().addAll("Tous", "En cours", "Planifié", "Suspendu", "Terminé");
        filter.setValue("En cours");
        filter.getStyleClass().add("dashboard-filter");
        header.getChildren().addAll(title, search, filter);

        GridPane rows = new GridPane();
        rows.getStyleClass().add("project-grid");
        double[] widths = {23, 20, 13, 14, 18, 12};
        for (int i = 0; i < widths.length; i++) {
            javafx.scene.layout.ColumnConstraints column = new javafx.scene.layout.ColumnConstraints();
            column.setPercentWidth(widths[i]);
            column.setHgrow(Priority.ALWAYS);
            rows.getColumnConstraints().add(column);
        }
        String[] headings = {"CHANTIER", "AVANCEMENT", "ÉTAT", "OUVRIERS", "FIN ESTIMÉE", ""};
        for (int i = 0; i < headings.length; i++) {
            Label label = new Label(headings[i]);
            label.getStyleClass().add("project-column-heading");
            label.setMaxWidth(Double.MAX_VALUE);
            GridPane.setHgrow(label, Priority.ALWAYS);
            rows.add(label, i, 0);
        }

        List<DashboardService.ProjectSummary> projects = data == null ? List.of() : data.projects();
        Runnable refreshRows = () -> renderProjectRows(rows, projects, search.getText(), filter.getValue());
        search.textProperty().addListener((observable, oldValue, newValue) -> refreshRows.run());
        filter.valueProperty().addListener((observable, oldValue, newValue) -> refreshRows.run());
        refreshRows.run();
        panel.getChildren().addAll(header, rows);
        return panel;
    }

    private void renderProjectRows(GridPane rows, List<DashboardService.ProjectSummary> projects,
                                   String query, String statusFilterValue) {
        rows.getChildren().removeIf(node -> GridPane.getRowIndex(node) != null && GridPane.getRowIndex(node) > 0);
        String normalizedQuery = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        Predicate<DashboardService.ProjectSummary> matches = project -> {
            Chantier chantier = project.chantier();
            boolean textMatch = chantier.getNom().toLowerCase(Locale.ROOT).contains(normalizedQuery)
                    || (chantier.getClient() != null && chantier.getClient().toLowerCase(Locale.ROOT).contains(normalizedQuery));
            boolean statusMatch = statusFilterValue == null || "Tous".equals(statusFilterValue)
                    || chantier.getEtat().equalsIgnoreCase(statusFilterValue);
            return textMatch && statusMatch;
        };
        List<DashboardService.ProjectSummary> visible = projects.stream().filter(matches).toList();
        if (visible.isEmpty()) {
            Label empty = new Label(projects.isEmpty() ? "Aucun chantier enregistré." : "Aucun chantier ne correspond à la recherche.");
            empty.getStyleClass().add("empty-dashboard-note");
            rows.add(empty, 0, 1, 6, 1);
            return;
        }
        for (int rowIndex = 0; rowIndex < visible.size(); rowIndex++) {
            DashboardService.ProjectSummary item = visible.get(rowIndex);
            Chantier chantier = item.chantier();
            Label name = new Label(chantier.getNom());
            name.getStyleClass().add("project-name");
            name.setWrapText(true);
            VBox nameCell = new VBox(3, name);
            if (chantier.getClient() != null && !chantier.getClient().isBlank()) {
                Label client = new Label(chantier.getClient());
                client.getStyleClass().add("project-client");
                nameCell.getChildren().add(client);
            }

            VBox progressCell = new VBox(5);
            HBox progressLabels = new HBox();
            Label progressTitle = new Label("Avancement");
            progressTitle.getStyleClass().add("project-client");
            Label progressValue = new Label(chantier.getAvancement() + "%");
            progressValue.getStyleClass().add("project-progress-value");
            HBox.setHgrow(progressTitle, Priority.ALWAYS);
            progressLabels.getChildren().addAll(progressTitle, progressValue);
            ProgressBar progressBar = new ProgressBar(chantier.getAvancement() / 100.0);
            progressBar.getStyleClass().add("project-progress");
            progressBar.setMaxWidth(Double.MAX_VALUE);
            progressCell.getChildren().addAll(progressLabels, progressBar);

            Label status = new Label(chantier.getEtat() == null ? "Inconnu" : chantier.getEtat());
            status.getStyleClass().addAll("status-pill", statusStyle(chantier.getEtat()));
            Label workers = new Label(item.ouvriers() + " ouvriers");
            workers.getStyleClass().add("project-cell-text");
            Label finish = new Label(formatDate(chantier.getDateFinPrevue()));
            finish.getStyleClass().add("project-cell-text");
            finish.setWrapText(true);
            Button details = new Button("Détails");
            details.getStyleClass().addAll("btn-secondary", "project-details-button");
            details.setOnAction(event -> navigateTo("chantiers"));

            int row = rowIndex + 1;
            List<javafx.scene.Node> cells = List.of(nameCell, progressCell, status, workers, finish, details);
            for (int column = 0; column < 6; column++) {
                javafx.scene.Node cell = cells.get(column);
                cell.getStyleClass().add("project-grid-cell");
                if (cell instanceof Region region) region.setMaxWidth(Double.MAX_VALUE);
                rows.add(cell, column, row);
            }
        }
    }

    private VBox buildExpensePanel(DashboardService.DashboardSnapshot data) {
        VBox panel = new VBox(12);
        panel.getStyleClass().addAll("panel", "dashboard-panel", "expense-panel");
        Label title = new Label("Répartition des dépenses");
        title.getStyleClass().add("section-title");
        Label caption = new Label("Montants enregistrés par catégorie");
        caption.getStyleClass().add("metric-note");

        List<DashboardService.ExpenseCategory> expenses = data == null ? List.of() : data.expenses();
        PieChart chart = new PieChart();
        chart.setLegendVisible(false);
        chart.setLabelsVisible(false);
        chart.setAnimated(false);
        chart.setClockwise(true);
        chart.setStartAngle(90);
        chart.setPrefSize(190, 190);
        chart.setMinSize(165, 165);
        String[] sliceStyles = {
                "expense-slice-sage", "expense-slice-blue", "expense-slice-violet",
                "expense-slice-amber", "expense-slice-rose", "expense-slice-slate"
        };
        for (DashboardService.ExpenseCategory category : expenses) {
            PieChart.Data slice = new PieChart.Data(category.label(), category.amount().doubleValue());
            String styleClass = sliceStyles[chart.getData().size() % sliceStyles.length];
            slice.nodeProperty().addListener((observable, oldNode, node) -> {
                if (node != null) node.getStyleClass().add(styleClass);
            });
            chart.getData().add(slice);
        }
        StackPane chartStack = new StackPane(chart);
        chartStack.getStyleClass().add("expense-chart-wrap");
        Circle hole = new Circle(44);
        hole.getStyleClass().add("expense-chart-hole");
        BigDecimal totalExpenses = data == null || data.spent() == null ? BigDecimal.ZERO : data.spent();
        Label chartTotal = new Label(abbreviatedMoney(totalExpenses));
        chartTotal.getStyleClass().add("expense-chart-total");
        StackPane chartCenter = new StackPane(hole, chartTotal);
        chartCenter.setAlignment(javafx.geometry.Pos.CENTER);
        StackPane.setAlignment(chartCenter, javafx.geometry.Pos.CENTER);
        chartStack.getChildren().add(chartCenter);

        VBox legend = new VBox(9);
        legend.getStyleClass().add("expense-legend");
        if (expenses.isEmpty()) {
            Label empty = new Label("Aucune dépense enregistrée.");
            empty.getStyleClass().add("empty-dashboard-note");
            legend.getChildren().add(empty);
        } else {
            for (int i = 0; i < expenses.size(); i++) {
                DashboardService.ExpenseCategory category = expenses.get(i);
                HBox line = new HBox(8);
                line.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                Label swatch = new Label();
                swatch.getStyleClass().add("expense-legend-swatch");
                swatch.getStyleClass().add(
                        sliceStyles[i % sliceStyles.length].replace("expense-slice-", "expense-swatch-")
                );
                Label categoryName = new Label(category.label());
                categoryName.getStyleClass().add("expense-legend-label");
                Label amount = new Label(percentOf(category.amount(), totalExpenses) + "%");
                amount.getStyleClass().add("expense-legend-percent");
                HBox.setHgrow(categoryName, Priority.ALWAYS);
                line.getChildren().addAll(swatch, categoryName, amount);
                legend.getChildren().add(line);
            }
        }
        panel.getChildren().addAll(title, caption, chartStack, legend);
        return panel;
    }

    private VBox buildQuickActions(DashboardService.DashboardSnapshot data) {
        VBox panel = new VBox(12);
        Label title = new Label("Accès rapides & actions");
        title.getStyleClass().add("section-title");
        HBox cards = new HBox(12);
        cards.getStyleClass().add("quick-actions-row");
        cards.getChildren().addAll(
                quickAction("M12 8v4l3 2M22 12a10 10 0 1 1-3-7.5", "Pointer les ouvriers", "Saisir la présence du jour", "action-amber",
                        () -> openAttendanceDialog(data)),
                quickAction("M5 3h14v18l-7-4-7 4zM9 8h6M9 12h6M9 16h3", "Ajouter une dépense", "Enregistrer un achat", "action-blue",
                        () -> navigateTo("depenses")),
                quickAction("M3 7l9-4 9 4-9 4-9-4zM3 7v10l9 4 9-4V7M12 11v10", "Inventaire stock", "Consulter les ressources", "action-green",
                        () -> navigateTo("materiaux")),
                quickAction("M7 3h7l5 5v13H7zM14 3v5h5M10 13h6M10 16h6", "Rapport PDF", "Exporter les indicateurs", "action-purple",
                        this::showPdfUnavailable)
        );
        panel.getChildren().addAll(title, cards);
        return panel;
    }

    private HBox quickAction(String icon, String title, String note, String style, Runnable action) {
        HBox card = new HBox(11);
        card.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        card.getStyleClass().add("quick-action-card");
        StackPane symbol = dashboardIcon(icon, "quick-action-icon", style);
        VBox copy = new VBox(4);
        Label heading = new Label(title);
        heading.getStyleClass().add("quick-action-title");
        Label description = new Label(note);
        description.getStyleClass().add("quick-action-note");
        copy.getChildren().addAll(heading, description);
        HBox.setHgrow(copy, Priority.ALWAYS);
        card.getChildren().addAll(symbol, copy);
        card.setOnMouseClicked(event -> action.run());
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private StackPane dashboardIcon(String path, String... styleClasses) {
        SVGPath icon = new SVGPath();
        icon.setContent(path);
        icon.getStyleClass().add("dashboard-line-icon");

        StackPane badge = new StackPane(icon);
        badge.getStyleClass().addAll(styleClasses);
        return badge;
    }

    private void openAttendanceDialog(DashboardService.DashboardSnapshot data) {
        if (sessionUtilisateur == null) {
            showUserError("Pointage impossible", "Une session utilisateur est nécessaire pour enregistrer un pointage.");
            return;
        }
        List<DashboardService.ProjectSummary> activeProjects = data == null ? List.of() : data.projects().stream()
                .filter(project -> project.chantier().getEtat() != null
                        && project.chantier().getEtat().equalsIgnoreCase("En cours"))
                .toList();
        if (activeProjects.isEmpty()) {
            ToastNotification.show(contentArea, "Aucun chantier en cours n'est disponible pour le pointage.");
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Pointage des ouvriers");
        dialog.setHeaderText("Enregistrer la présence du jour");
        ButtonType saveType = new ButtonType("Enregistrer", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        ComboBox<DashboardService.ProjectSummary> projectBox = new ComboBox<>(FXCollections.observableArrayList(activeProjects));
        projectBox.setConverter(new StringConverter<>() {
            @Override public String toString(DashboardService.ProjectSummary item) {
                return item == null ? "" : item.chantier().getNom();
            }
            @Override public DashboardService.ProjectSummary fromString(String value) { return null; }
        });
        projectBox.setMaxWidth(Double.MAX_VALUE);
        ComboBox<Ouvrier> workerBox = new ComboBox<>();
        workerBox.setConverter(new StringConverter<>() {
            @Override public String toString(Ouvrier worker) {
                return worker == null ? "" : worker.getNom() + " " + worker.getPrenom();
            }
            @Override public Ouvrier fromString(String value) { return null; }
        });
        workerBox.setMaxWidth(Double.MAX_VALUE);
        ComboBox<String> statusBox = new ComboBox<>(FXCollections.observableArrayList("Present", "Absent", "Retard"));
        statusBox.setValue("Present");
        Spinner<Double> hours = new Spinner<>();
        hours.setValueFactory(new SpinnerValueFactory.DoubleSpinnerValueFactory(0, 24, 8, 0.5));
        hours.setEditable(true);
        hours.setMaxWidth(Double.MAX_VALUE);

        Runnable refreshWorkers = () -> {
            DashboardService.ProjectSummary selected = projectBox.getValue();
            if (selected == null) return;
            try {
                workerBox.setItems(FXCollections.observableArrayList(
                        dashboardService.listerOuvriersAffectes(selected.chantier().getIdChantier())));
                if (!workerBox.getItems().isEmpty()) workerBox.getSelectionModel().selectFirst();
            } catch (DatabaseException e) {
                workerBox.getItems().clear();
                showUserError("Chargement du pointage impossible", e.getMessage());
            }
        };
        projectBox.setOnAction(event -> refreshWorkers.run());
        projectBox.getSelectionModel().selectFirst();
        refreshWorkers.run();

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(12);
        form.add(new Label("Chantier"), 0, 0);
        form.add(projectBox, 1, 0);
        form.add(new Label("Ouvrier"), 0, 1);
        form.add(workerBox, 1, 1);
        form.add(new Label("Statut"), 0, 2);
        form.add(statusBox, 1, 2);
        form.add(new Label("Heures"), 0, 3);
        form.add(hours, 1, 3);
        GridPane.setHgrow(projectBox, Priority.ALWAYS);
        GridPane.setHgrow(workerBox, Priority.ALWAYS);
        GridPane.setHgrow(statusBox, Priority.ALWAYS);
        GridPane.setHgrow(hours, Priority.ALWAYS);
        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().setPrefWidth(430);
        applyWorkspaceDialogTheme(dialog);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == saveType) {
            DashboardService.ProjectSummary project = projectBox.getValue();
            Ouvrier worker = workerBox.getValue();
            if (project == null || worker == null) {
                showUserError("Pointage incomplet", "Choisissez un chantier et un ouvrier affecté.");
                return;
            }
            try {
                dashboardService.enregistrerPointage(worker.getIdOuvrier(), project.chantier().getIdChantier(),
                        sessionUtilisateur.getIdUser(), statusBox.getValue(), BigDecimal.valueOf(hours.getValue()));
                ToastNotification.show(contentArea, "Pointage enregistré pour " + worker.getNom() + " " + worker.getPrenom()
                        + " : " + statusBox.getValue().toLowerCase(Locale.FRENCH) + ".");
                showDashboard();
            } catch (DatabaseException | IllegalArgumentException e) {
                showUserError("Erreur de pointage", e.getMessage());
            }
        }
    }

    private void showPdfUnavailable() {
        ToastNotification.show(contentArea, "L'export PDF n'est pas encore intégré.");
    }

    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        applyWorkspaceDialogTheme(alert);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void applyWorkspaceDialogTheme(Dialog<?> dialog) {
        var stylesheet = MainController.class.getResource("/css/style.css");
        if (stylesheet == null) {
            throw new IllegalStateException("Missing workspace stylesheet: /css/style.css");
        }

        String stylesheetUrl = stylesheet.toExternalForm();
        if (!dialog.getDialogPane().getStylesheets().contains(stylesheetUrl)) {
            dialog.getDialogPane().getStylesheets().add(stylesheetUrl);
        }
    }

    private String presenceBadge(DashboardService.DashboardSnapshot data) {
        if (data.assignedWorkers() <= 0) return "Aucun ouvrier affecté";
        int percentage = (int) Math.round(data.presentWorkers() * 100.0 / data.assignedWorkers());
        return percentage + "% présents";
    }

    private String statusStyle(String status) {
        if (status == null) return "status-inactive";
        return switch (status.toLowerCase(Locale.ROOT)) {
            case "en cours" -> "status-active";
            case "terminé", "termine" -> "status-complete";
            case "planifié", "planifie" -> "status-planned";
            case "suspendu" -> "status-warning";
            default -> "status-inactive";
        };
    }

    private int percentOf(BigDecimal amount, BigDecimal total) {
        return total == null || total.signum() <= 0 ? 0 : (int) Math.round(amount.doubleValue() * 100 / total.doubleValue());
    }

    private String formatMoney(BigDecimal amount) {
        NumberFormat format = NumberFormat.getNumberInstance(Locale.FRENCH);
        format.setMaximumFractionDigits(0);
        format.setMinimumFractionDigits(0);
        return format.format(amount == null ? BigDecimal.ZERO : amount) + " DH";
    }

    private String abbreviatedMoney(BigDecimal amount) {
        double value = amount == null ? 0 : amount.doubleValue();
        if (value >= 1_000_000) return String.format(Locale.FRANCE, "%.1f M", value / 1_000_000);
        if (value >= 1_000) return String.format(Locale.FRANCE, "%.0f k", value / 1_000);
        return String.format(Locale.FRANCE, "%.0f", value);
    }

    private String formatDate(LocalDate date) {
        return date == null ? "À définir" : date.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.FRENCH));
    }

    private String initialsFor(String fullName) {
        if (fullName == null || fullName.isBlank()) return "?";
        String[] parts = fullName.trim().split("\\s+");
        StringBuilder initials = new StringBuilder();
        for (int i = 0; i < Math.min(2, parts.length); i++) initials.append(parts[i].charAt(0));
        return initials.toString().toUpperCase(Locale.ROOT);
    }

    private String capitalizeFirst(String text) {
        if (text == null || text.isEmpty()) return text;
        return text.substring(0, 1).toUpperCase(Locale.FRENCH) + text.substring(1);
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
        if (!UserSession.getInstance().isAdmin()) {
            showInfo("Accès refusé", "La gestion des utilisateurs est réservée aux administrateurs.");
            return;
        }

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

        } catch (DatabaseException e) {

            showUserError(
                    "Chargement des utilisateurs impossible",
                    e.getMessage()
            );
        } catch (SecurityException | IllegalArgumentException e) {
            showUserError("Chargement des utilisateurs impossible", e.getMessage());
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
        TableContextMenuSupport.install(
                table,
                this::showUtilisateurDetails,
                this::populateForm,
                utilisateur -> {
                    selectedUtilisateur = utilisateur;
                    deleteUtilisateur();
                },
                () -> UserSession.getInstance().isAdmin(),
                () -> UserSession.getInstance().isAdmin()
        );

        return table;
    }

    private void showUtilisateurDetails(Utilisateur utilisateur) {
        ToastNotification.show(utilisateurTable,
                "Nom : " + utilisateur.getNom()
                        + "\nIdentifiant : " + utilisateur.getLogin()
                        + "\nRôle : " + roleNames.getOrDefault(
                                utilisateur.getIdRole(), "Inconnu")
                        + "\nStatut : " + (utilisateur.isActif() ? "Actif" : "Inactif")
        );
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

    private void loadRoleOptions() throws DatabaseException {
        List<RoleOption> roles = new ArrayList<>();
        for (Map.Entry<Integer, String> entry : utilisateurService.listerRoles().entrySet()) {
            RoleOption role = new RoleOption(entry.getKey(), entry.getValue());
            roles.add(role);
            roleNames.put(role.id(), role.name());
        }

        roleBox.setItems(
                FXCollections.observableArrayList(roles)
        );
    }

    private void refreshUtilisateurs() throws DatabaseException {

        utilisateurs.setAll(
                utilisateurService.listerTous()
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

                utilisateurService.ajouter(utilisateur);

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

                if (utilisateurService.modifier(utilisateur)) {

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

        } catch (DatabaseException | SecurityException | IllegalArgumentException e) {
            showUserError(
                    creating ? "Création de l'utilisateur impossible"
                            : "Modification de l'utilisateur impossible",
                    e.getMessage()
            );
        }
    }

    private void deleteUtilisateur() {

        if (!UserSession.getInstance().isAdmin()) {
            showUserError("Accès refusé", "La suppression est réservée aux administrateurs.");
            return;
        }

        if (selectedUtilisateur == null) {

            showUserError(
                    "Suppression impossible",
                    "Sélectionnez un utilisateur à supprimer."
            );

            return;
        }

        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION
        );
        applyWorkspaceDialogTheme(confirmation);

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
                    utilisateurService.supprimer(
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

        } catch (DatabaseException | SecurityException | IllegalArgumentException e) {
            showUserError("Suppression de l'utilisateur impossible", e.getMessage());
        }
    }

    private boolean validateForm(boolean passwordRequired) {

        clearInvalidFormFields();

        if (nomField.getText().isBlank()) {
            invalidField(nomField);
            showUserError("Informations incomplètes", "Le nom complet est obligatoire.");
            return false;
        }
        if (loginField.getText().isBlank()) {
            invalidField(loginField);

            showUserError(
                    "Informations incomplètes",
                    "L'identifiant est obligatoire."
            );

            return false;
        }

        if (
                passwordRequired
                        && passwordField.getText().isBlank()
        ) {
            invalidField(passwordField);

            showUserError(
                    "Informations incomplètes",
                    "Le mot de passe est obligatoire pour créer un compte."
            );

            return false;
        }

        if (roleBox.getValue() == null) {
            invalidField(roleBox);

            showUserError(
                    "Rôle manquant",
                    "Veuillez sélectionner un rôle."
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
        clearInvalidFormFields();
        actifCheckBox.setSelected(true);

        formModeLabel.setText("Nouvel utilisateur");
        saveButton.setText("Créer");
        deleteButton.setDisable(true);

        setFormFeedback("", false);
    }

    private void invalidField(javafx.scene.control.Control control) {
        if (!control.getStyleClass().contains("input-invalid")) control.getStyleClass().add("input-invalid");
        control.requestFocus();
    }

    private void clearInvalidFormFields() {
        if (nomField == null) return;
        for (javafx.scene.control.Control control : new javafx.scene.control.Control[]{nomField, loginField, passwordField, roleBox}) {
            control.getStyleClass().remove("input-invalid");
        }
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
            if (success) ToastNotification.show(statusLabel, message);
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

    private void applyRoleBasedNavigation() {
        boolean admin = UserSession.getInstance().isAdmin();
        userNavigationButton.setVisible(admin);
        userNavigationButton.setManaged(admin);
        administrationSectionLabel.setVisible(admin);
        administrationSectionLabel.setManaged(admin);
    }

    private void showUserError(String title, String message) {
        String details = message == null || message.isBlank()
                ? "Une erreur est survenue pendant la gestion des utilisateurs."
                : message;
        setFormFeedback(title + " : " + details, false);
        Alert alert = new Alert(Alert.AlertType.ERROR);
        applyWorkspaceDialogTheme(alert);
        alert.setTitle("Gestion des utilisateurs");
        alert.setHeaderText(title);
        alert.setContentText(details);
        alert.showAndWait();
    }

    private record RoleOption(int id, String name) {

        @Override
        public String toString() {
            return name;
        }
    }
}
