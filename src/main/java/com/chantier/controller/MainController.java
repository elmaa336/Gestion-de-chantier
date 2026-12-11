package com.chantier.controller;

import com.chantier.MainApp;
import com.chantier.model.Chantier;
import com.chantier.model.Ouvrier;
import com.chantier.model.Utilisateur;
import com.chantier.service.DashboardService;
import com.chantier.service.StatistiquesService;
import com.chantier.service.UtilisateurService;
import com.chantier.service.dto.TableauBordStatistiques;
import com.chantier.util.AppExecutors;
import com.chantier.util.AppPreferences;
import com.chantier.util.BusEvenementsDonnees;
import com.chantier.util.DatabaseException;
import com.chantier.util.I18n;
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
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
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
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.chart.BarChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.chart.AreaChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;
import javafx.util.StringConverter;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

public class MainController {

    @FXML private Label userAvatarLabel;
    @FXML private Label sidebarAvatarLabel;
    @FXML private StackPane sidebarBrandBadge;
    @FXML private Label sidebarBrandTitle;
    @FXML private Button sidebarCollapseButton;
    @FXML private SVGPath sidebarCollapseIcon;
    @FXML private HBox workspaceCard;
    @FXML private Label workspaceAvatarLabel;
    @FXML private Label workspaceNameLabel;
    @FXML private Label workspaceRoleLabel;
    @FXML private VBox workspaceInfo;
    @FXML private SVGPath workspaceChevron;
    @FXML private VBox navListBox;
    @FXML private VBox sidebarProfileInfo;
    @FXML private HBox headerSearchBox;
    @FXML private TextField headerSearchField;
    @FXML private Label workspaceSectionLabel;
    @FXML private VBox sidebarUpdateCard;
    @FXML private Label sidebarProfileName;
    @FXML private Label sidebarProfileRole;
    @FXML private Label pageBreadcrumbLabel;
    @FXML private Button headerThemeButton;
    @FXML private SVGPath headerThemeIcon;
    @FXML private Button headerLanguageButton;
    @FXML private Button notificationButton;
    @FXML private Region notificationBadgeDot;
    @FXML private Button headerProfileButton;
    @FXML private VBox sidebarNav;
    @FXML private Label administrationSectionLabel;
    @FXML private Button userNavigationButton;
    @FXML private StackPane contentArea;

    private record NavItemParts(HBox row, Label label, Region spacer, Region activeIndicator) {}
    private record ChartCard(VBox card, VBox body) {}

    private final UtilisateurService utilisateurService = new UtilisateurService();
    private final DashboardService dashboardService = new DashboardService();
    private final StatistiquesService statistiquesService = new StatistiquesService();

    private VBox conteneurBarresAvancement;
    private VBox conteneurCamembertStatuts;

    private Task<DashboardService.DashboardSnapshot> activeDashboardTask;
    private Task<TableauBordStatistiques> activeChartsTask;
    private Task<Long> activeNotificationTask;
    private final List<KeyCombination> registeredAccelerators = new ArrayList<>();
    private boolean disposed;

    private final java.util.function.Consumer<BusEvenementsDonnees.TypeEvenement>
            abonneGraphiques = this::onDataEvent;

    private final Map<Integer, String> roleNames = new HashMap<>();
    private final Map<Button, TranslateTransition> hoverTransitions = new HashMap<>();
    private final Map<Button, String> navigationLabels = new LinkedHashMap<>();
    private final Map<Button, NavItemParts> navItemParts = new LinkedHashMap<>();
    private ContextMenu headerProfileMenu;
    private ContextMenu headerSearchMenu;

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
    private String sessionRole;
    private boolean sidebarCollapsed;
    private String currentRoute = "dashboard";

    @FXML
    private void initialize() {
        UserSession userSession = UserSession.getInstance();
        sessionUtilisateur = userSession.getUtilisateur();
        sessionRole = userSession.getRoleName() == null
                ? I18n.get("sidebar.role.unknown")
                : userSession.getRoleName();

        String displayName = sessionUtilisateur == null
                ? I18n.get("sidebar.user.default")
                : sessionUtilisateur.getNom();
        String displayRole = sessionUtilisateur == null
                ? I18n.get("sidebar.role.unauthenticated")
                : sessionRole;
        String initials = initialsFor(displayName);
        sidebarProfileName.setText(displayName);
        sidebarProfileRole.setText(displayRole);
        workspaceNameLabel.setText(displayName);
        workspaceRoleLabel.setText(displayRole);
        userAvatarLabel.setText(initials.substring(0, 1));
        sidebarAvatarLabel.setText(initials);
        workspaceAvatarLabel.setText(initials.substring(0, 1));
        if (headerProfileButton != null) {
            headerProfileButton.setTooltip(new Tooltip(displayName + " · " + displayRole));
        }

        refreshPreferenceButtons();
        indexSidebarNavigation();
        configureHeaderSearch();
        configureSidebarShortcuts();
        applyInitialSidebarState();
        applyRoleBasedNavigation();
        BusEvenementsDonnees.getInstance().abonner(abonneGraphiques);

        configureNavigationMotion();
        showDashboard();
    }

    /**
     * Libère les abonnements, tâches asynchrones, animations, menus et raccourcis clavier
     * avant un rechargement de vue, une déconnexion ou la fermeture de l'application.
     */
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        BusEvenementsDonnees.getInstance().desabonner(abonneGraphiques);
        cancelTask(activeDashboardTask);
        cancelTask(activeChartsTask);
        cancelTask(activeNotificationTask);
        activeDashboardTask = null;
        activeChartsTask = null;
        activeNotificationTask = null;

        if (sidebarTimeline != null) {
            sidebarTimeline.stop();
        }
        for (TranslateTransition transition : hoverTransitions.values()) {
            transition.stop();
        }
        hoverTransitions.clear();
        if (headerProfileMenu != null && headerProfileMenu.isShowing()) {
            headerProfileMenu.hide();
        }
        if (headerSearchMenu != null && headerSearchMenu.isShowing()) {
            headerSearchMenu.hide();
        }
        if (sidebarNav != null && sidebarNav.getScene() != null) {
            for (KeyCombination combo : registeredAccelerators) {
                sidebarNav.getScene().getAccelerators().remove(combo);
            }
        }
        registeredAccelerators.clear();
    }

    private void cancelTask(Task<?> task) {
        if (task != null && task.isRunning()) {
            task.cancel();
        }
    }

    private void onDataEvent(BusEvenementsDonnees.TypeEvenement type) {
        if (disposed) {
            return;
        }
        if (type == BusEvenementsDonnees.TypeEvenement.STOCK) {
            refreshNotificationBadgeAsync(false);
        }
        rafraichirGraphiques();
    }

    private void applyInitialSidebarState() {
        if (!AppPreferences.isSidebarCollapsed()) {
            return;
        }
        sidebarCollapsed = true;
        if (!sidebarNav.getStyleClass().contains("sidebar-collapsed")) {
            sidebarNav.getStyleClass().add("sidebar-collapsed");
        }
        sidebarNav.setPrefWidth(SIDEBAR_COLLAPSED_WIDTH);
        sidebarNav.setMinWidth(SIDEBAR_COLLAPSED_WIDTH);
        sidebarNav.setMaxWidth(SIDEBAR_COLLAPSED_WIDTH);
        applySidebarExpandedVisibility(false);
        String action = I18n.get("nav.expand");
        sidebarCollapseButton.setAccessibleText(action);
        sidebarCollapseButton.setTooltip(new Tooltip(action));
        sidebarCollapseIcon.setContent(ICON_SIDEBAR_EXPAND);
    }

    public void openRoute(String route) {
        if (route == null || route.isBlank() || "dashboard".equals(route)) {
            navigateTo("dashboard");
        } else {
            navigateTo(route);
        }
    }

    private static final String ICON_SUN =
            "M12 3v2M12 19v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M3 12h2M19 12h2"
                    + "M6.34 17.66l-1.41 1.41M19.07 4.93l-1.41 1.41M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8z";
    private static final String ICON_MOON =
            "M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z";

    @FXML
    private void handleToggleTheme() {
        AppPreferences.toggleTheme();
        refreshPreferenceButtons();
    }

    @FXML
    private void handleToggleLanguage() {
        String routeToRestore = currentRoute;
        AppPreferences.toggleLanguage();
        try {
            MainApp.reloadMainView(routeToRestore);
        } catch (IOException e) {
            showUserError(I18n.get("common.error"), e.getMessage());
        }
    }

    @FXML
    private void handleProfileMenu() {
        if (headerProfileButton == null) {
            return;
        }
        if (headerProfileMenu != null && headerProfileMenu.isShowing()) {
            headerProfileMenu.hide();
            return;
        }

        String displayName = sessionUtilisateur == null
                ? I18n.get("sidebar.user.default")
                : sessionUtilisateur.getNom();
        String displayRole = sessionUtilisateur == null
                ? I18n.get("sidebar.role.unauthenticated")
                : sessionRole;

        VBox headerBox = new VBox(2);
        headerBox.getStyleClass().add("profile-menu-header");
        Label nameLabel = new Label(displayName);
        nameLabel.getStyleClass().add("profile-menu-name");
        Label roleLabel = new Label(displayRole);
        roleLabel.getStyleClass().add("profile-menu-role");
        headerBox.getChildren().addAll(nameLabel, roleLabel);
        CustomMenuItem identityItem = new CustomMenuItem(headerBox, false);
        identityItem.getStyleClass().add("profile-menu-identity");

        MenuItem newSiteItem = new MenuItem(I18n.get("nav.new_project"));
        newSiteItem.setOnAction(e -> handleNewChantier());

        boolean light = AppPreferences.isLightTheme();
        MenuItem themeItem = new MenuItem((light ? "☾  " : "☀  ")
                + I18n.get(light ? "theme.toggle.to_dark" : "theme.toggle.to_light"));
        themeItem.setOnAction(e -> handleToggleTheme());

        MenuItem langItem = new MenuItem("🌐  " + I18n.get("lang.toggle.label"));
        langItem.setOnAction(e -> handleToggleLanguage());

        MenuItem logoutItem = new MenuItem(I18n.get("nav.logout"));
        logoutItem.getStyleClass().add("profile-menu-logout");
        logoutItem.setOnAction(e -> handleLogout());

        headerProfileMenu = new ContextMenu(
                identityItem,
                new SeparatorMenuItem(),
                newSiteItem,
                themeItem,
                langItem,
                new SeparatorMenuItem(),
                logoutItem
        );
        headerProfileMenu.getStyleClass().add("header-profile-menu");
        AppPreferences.applyTo(headerProfileMenu);
        headerProfileMenu.show(headerProfileButton, Side.BOTTOM, -132, 8);
        AppPreferences.applyTo(headerProfileMenu);
    }

    private void refreshPreferenceButtons() {
        boolean light = AppPreferences.isLightTheme();
        if (headerThemeIcon != null) {
            headerThemeIcon.setContent(light ? ICON_MOON : ICON_SUN);
        }
        if (headerThemeButton != null) {
            String tooltipText = I18n.get(light ? "theme.tooltip.to_dark" : "theme.tooltip.to_light");
            headerThemeButton.setAccessibleText(tooltipText);
            headerThemeButton.setTooltip(new Tooltip(tooltipText));
        }
        if (headerLanguageButton != null) {
            headerLanguageButton.setText(AppPreferences.getLanguage().shortLabel());
            String langTooltip = I18n.get("lang.toggle.tooltip");
            headerLanguageButton.setAccessibleText(langTooltip);
            headerLanguageButton.setTooltip(new Tooltip(langTooltip));
        }
    }

    private void indexSidebarNavigation() {
        navigationLabels.clear();
        navItemParts.clear();
        if (navListBox != null) {
            for (Node node : navListBox.getChildren()) {
                if (node instanceof Button button && button.getStyleClass().contains("nav-item")) {
                    enhanceNavigationButton(button);
                }
            }
        }
        for (Node node : sidebarNav.getChildren()) {
            if (node instanceof Button button && button.getStyleClass().contains("nav-item")) {
                enhanceNavigationButton(button);
            }
        }
    }

    private void enhanceNavigationButton(Button button) {
        String labelText = button.getText();
        navigationLabels.put(button, labelText);
        button.setAccessibleText(labelText);

        Node existingGraphic = button.getGraphic();
        StackPane iconWrap = new StackPane();
        iconWrap.getStyleClass().add("nav-icon-wrap");
        iconWrap.setMinSize(20, 20);
        iconWrap.setPrefSize(20, 20);
        iconWrap.setMaxSize(20, 20);
        if (existingGraphic != null) {
            iconWrap.getChildren().add(existingGraphic);
        }

        Label textLabel = new Label(labelText);
        textLabel.getStyleClass().add("nav-item-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Region activeIndicator = new Region();
        activeIndicator.getStyleClass().add("nav-active-indicator");
        activeIndicator.setMinSize(3, 24);
        activeIndicator.setPrefSize(3, 24);
        activeIndicator.setMaxSize(3, 24);
        boolean isActive = button.getStyleClass().contains("nav-item-active");
        activeIndicator.setOpacity(isActive ? 1.0 : 0.0);
        activeIndicator.setScaleY(isActive ? 1.0 : 0.35);

        HBox row = new HBox(12, iconWrap, textLabel, spacer, activeIndicator);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("nav-item-row");
        row.prefWidthProperty().bind(button.widthProperty().subtract(18));

        button.setText("");
        button.setGraphic(row);
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        navItemParts.put(button, new NavItemParts(row, textLabel, spacer, activeIndicator));
    }

    private void configureHeaderSearch() {
        if (headerSearchField == null) {
            return;
        }
        headerSearchField.focusedProperty().addListener((obs, oldVal, focused) -> {
            if (headerSearchBox == null) {
                return;
            }
            if (focused) {
                if (!headerSearchBox.getStyleClass().contains("focused")) {
                    headerSearchBox.getStyleClass().add("focused");
                }
            } else {
                headerSearchBox.getStyleClass().remove("focused");
            }
        });

        headerSearchField.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                headerSearchField.clear();
                if (headerSearchMenu != null) {
                    headerSearchMenu.hide();
                }
                contentArea.requestFocus();
            }
        });

        headerSearchField.textProperty().addListener((obs, oldVal, newVal) -> {
            String query = newVal == null ? "" : newVal.trim().toLowerCase(Locale.ROOT);
            boolean isAdmin = UserSession.getInstance().isAdmin();
            List<Button> matchedButtons = new ArrayList<>();
            for (Map.Entry<Button, String> entry : navigationLabels.entrySet()) {
                Button button = entry.getKey();
                if (button == userNavigationButton && !isAdmin) {
                    continue;
                }
                boolean matches = query.isEmpty() || entry.getValue().toLowerCase(Locale.ROOT).contains(query);
                button.setVisible(matches);
                button.setManaged(matches);
                if (!query.isEmpty() && matches) {
                    matchedButtons.add(button);
                }
            }
            updateHeaderSearchPopup(query, matchedButtons);
        });
    }

    private void updateHeaderSearchPopup(String query, List<Button> matchedButtons) {
        if (headerSearchMenu != null && headerSearchMenu.isShowing()) {
            headerSearchMenu.hide();
        }
        if (query.isEmpty() || matchedButtons.isEmpty() || headerSearchBox == null) {
            return;
        }
        ContextMenu menu = new ContextMenu();
        menu.getStyleClass().add("header-search-menu");
        for (Button button : matchedButtons) {
            String label = navigationLabels.getOrDefault(button, button.getText());
            String route = String.valueOf(button.getUserData());
            MenuItem item = new MenuItem(label);
            item.setOnAction(e -> {
                navigateTo(route);
                headerSearchField.clear();
                menu.hide();
            });
            menu.getItems().add(item);
        }
        headerSearchMenu = menu;
        AppPreferences.applyTo(menu);
        menu.show(headerSearchBox, Side.BOTTOM, 0, 6);
        AppPreferences.applyTo(menu);
    }

    @FXML
    private void handleHeaderSearchAction() {
        if (headerSearchField == null) {
            return;
        }
        String query = headerSearchField.getText() == null
                ? "" : headerSearchField.getText().trim().toLowerCase(Locale.ROOT);
        if (query.isEmpty()) {
            return;
        }
        for (Map.Entry<Button, String> entry : navigationLabels.entrySet()) {
            Button button = entry.getKey();
            if (button.isVisible() && entry.getValue().toLowerCase(Locale.ROOT).contains(query)) {
                navigateTo(String.valueOf(button.getUserData()));
                headerSearchField.clear();
                if (headerSearchMenu != null) {
                    headerSearchMenu.hide();
                }
                return;
            }
        }
    }

    private static final double SIDEBAR_EXPANDED_WIDTH = 260.0;
    private static final double SIDEBAR_COLLAPSED_WIDTH = 72.0;
    private static final String ICON_SIDEBAR_COLLAPSE =
            "M4 5a2 2 0 0 1 2-2h12a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V5z M9.5 3v18 M15.5 9.5L13 12l2.5 2.5";
    private static final String ICON_SIDEBAR_EXPAND =
            "M4 5a2 2 0 0 1 2-2h12a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V5z M9.5 3v18 M13.5 9.5L16 12l-2.5 2.5";
    private Timeline sidebarTimeline;

    private void configureSidebarShortcuts() {
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(sidebarNav.widthProperty());
        clip.heightProperty().bind(sidebarNav.heightProperty());
        sidebarNav.setClip(clip);

        String collapseTooltip = I18n.get("nav.collapse");
        sidebarCollapseButton.setAccessibleText(collapseTooltip);
        sidebarCollapseButton.setTooltip(new Tooltip(collapseTooltip));

        sidebarNav.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (oldScene != null) {
                for (KeyCombination combo : registeredAccelerators) {
                    oldScene.getAccelerators().remove(combo);
                }
            }
            registeredAccelerators.clear();
            if (newScene == null || disposed) {
                return;
            }
            registerAccelerator(newScene,
                    new KeyCodeCombination(KeyCode.K, KeyCombination.CONTROL_DOWN),
                    () -> {
                        if (headerSearchField != null) {
                            headerSearchField.requestFocus();
                            headerSearchField.selectAll();
                        }
                    });
            registerAccelerator(newScene,
                    new KeyCodeCombination(KeyCode.B, KeyCombination.CONTROL_DOWN),
                    this::toggleSidebar);
            registerAccelerator(newScene,
                    new KeyCodeCombination(KeyCode.F5),
                    this::refreshCurrentRoute);
            registerAccelerator(newScene,
                    new KeyCodeCombination(KeyCode.R, KeyCombination.CONTROL_DOWN),
                    this::refreshCurrentRoute);
        });
    }

    private void registerAccelerator(javafx.scene.Scene scene, KeyCombination combo, Runnable action) {
        registeredAccelerators.add(combo);
        scene.getAccelerators().put(combo, action);
    }

    private void refreshCurrentRoute() {
        if (disposed) {
            return;
        }
        navigateTo(currentRoute);
        ToastNotification.show(contentArea, I18n.get("common.refreshed"));
    }

    @FXML
    private void toggleSidebar() {
        sidebarCollapsed = !sidebarCollapsed;
        AppPreferences.setSidebarCollapsed(sidebarCollapsed);
        if (sidebarTimeline != null) {
            sidebarTimeline.stop();
        }

        if (sidebarCollapsed) {
            sidebarNav.getStyleClass().add("sidebar-collapsed");
            applySidebarExpandedVisibility(false);
        } else {
            sidebarNav.getStyleClass().remove("sidebar-collapsed");
        }

        double targetWidth = sidebarCollapsed ? SIDEBAR_COLLAPSED_WIDTH : SIDEBAR_EXPANDED_WIDTH;
        double startWidth = sidebarNav.getWidth() > 0
                ? sidebarNav.getWidth()
                : (sidebarCollapsed ? SIDEBAR_EXPANDED_WIDTH : SIDEBAR_COLLAPSED_WIDTH);

        sidebarTimeline = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(sidebarNav.prefWidthProperty(), startWidth),
                        new KeyValue(sidebarNav.minWidthProperty(), startWidth),
                        new KeyValue(sidebarNav.maxWidthProperty(), startWidth)),
                new KeyFrame(Duration.millis(200),
                        new KeyValue(sidebarNav.prefWidthProperty(), targetWidth, Interpolator.EASE_BOTH),
                        new KeyValue(sidebarNav.minWidthProperty(), targetWidth, Interpolator.EASE_BOTH),
                        new KeyValue(sidebarNav.maxWidthProperty(), targetWidth, Interpolator.EASE_BOTH))
        );
        sidebarTimeline.setOnFinished(event -> {
            if (!sidebarCollapsed) {
                applySidebarExpandedVisibility(true);
            }
        });
        sidebarTimeline.play();

        String action = I18n.get(sidebarCollapsed ? "nav.expand" : "nav.collapse");
        sidebarCollapseButton.setAccessibleText(action);
        sidebarCollapseButton.setTooltip(new Tooltip(action));
        sidebarCollapseIcon.setContent(sidebarCollapsed ? ICON_SIDEBAR_EXPAND : ICON_SIDEBAR_COLLAPSE);
    }

    private void applySidebarExpandedVisibility(boolean showText) {
        if (sidebarBrandBadge != null) {
            sidebarBrandBadge.setVisible(showText);
            sidebarBrandBadge.setManaged(showText);
        }
        sidebarBrandTitle.setVisible(showText);
        sidebarBrandTitle.setManaged(showText);
        if (workspaceSectionLabel != null) {
            workspaceSectionLabel.setVisible(showText);
            workspaceSectionLabel.setManaged(showText);
        }
        if (sidebarUpdateCard != null) {
            sidebarUpdateCard.setVisible(showText);
            sidebarUpdateCard.setManaged(showText);
        }
        workspaceInfo.setVisible(showText);
        workspaceInfo.setManaged(showText);
        if (workspaceChevron != null) {
            workspaceChevron.setVisible(showText);
            workspaceChevron.setManaged(showText);
        }
        administrationSectionLabel.setVisible(showText && UserSession.getInstance().isAdmin());
        administrationSectionLabel.setManaged(showText && UserSession.getInstance().isAdmin());
        if (sidebarAvatarLabel != null) {
            sidebarAvatarLabel.setVisible(showText);
            sidebarAvatarLabel.setManaged(showText);
        }
        sidebarProfileInfo.setVisible(showText);
        sidebarProfileInfo.setManaged(showText);

        for (Map.Entry<Button, String> entry : navigationLabels.entrySet()) {
            Button button = entry.getKey();
            NavItemParts parts = navItemParts.get(button);
            if (parts != null) {
                parts.label().setVisible(showText);
                parts.label().setManaged(showText);
                parts.spacer().setVisible(showText);
                parts.spacer().setManaged(showText);
                parts.activeIndicator().setVisible(showText);
                parts.activeIndicator().setManaged(showText);
                parts.row().prefWidthProperty().unbind();
                if (showText) {
                    parts.row().prefWidthProperty().bind(button.widthProperty().subtract(18));
                    parts.row().setAlignment(Pos.CENTER_LEFT);
                    parts.row().setSpacing(12);
                } else {
                    parts.row().setPrefWidth(Region.USE_COMPUTED_SIZE);
                    parts.row().setAlignment(Pos.CENTER);
                    parts.row().setSpacing(0);
                }
            }
            button.setTooltip(showText ? null : new Tooltip(entry.getValue()));
        }
    }

    @FXML
    private void handleNavigation(ActionEvent event) {
        Button button = (Button) event.getSource();
        navigateTo(String.valueOf(button.getUserData()));
    }

    @FXML
    private void handleLogout() {
        UserSession.getInstance().clear();
        try {
            MainApp.showLoginView();
        } catch (IOException e) {
            throw new IllegalStateException("Unable to return to the login view.", e);
        }
    }

    @FXML
    private void handleNewChantier() {
        navigateTo("chantiers");
    }

    @FXML
    private void handleNotifications() {
        refreshNotificationBadgeAsync(true);
    }

    private void refreshNotificationBadgeAsync(boolean showToast) {
        cancelTask(activeNotificationTask);
        Task<Long> task = new Task<>() {
            @Override
            protected Long call() throws DatabaseException {
                return dashboardService.compterMateriauxCritiques();
            }
        };
        activeNotificationTask = task;

        task.setOnSucceeded(event -> {
            if (disposed || task != activeNotificationTask) {
                return;
            }
            long count = task.getValue() == null ? 0L : task.getValue();
            updateNotificationBadge(count);
            if (showToast) {
                ToastNotification.show(contentArea, count == 0
                        ? I18n.get("nav.notifications.none")
                        : I18n.format("nav.notifications.count", count));
            }
        });

        task.setOnFailed(event -> {
            if (disposed || task != activeNotificationTask) {
                return;
            }
            if (showToast) {
                Throwable ex = task.getException();
                showUserError(I18n.get("nav.notifications.error"),
                        ex == null ? null : ex.getMessage());
            }
        });

        AppExecutors.submit(task);
    }

    private void updateNotificationBadge(long criticalCount) {
        if (notificationBadgeDot != null) {
            notificationBadgeDot.setVisible(criticalCount > 0);
        }
        if (notificationButton != null) {
            notificationButton.setTooltip(new Tooltip(criticalCount == 0
                    ? I18n.get("nav.notifications.none")
                    : I18n.format("nav.notifications.count", criticalCount)));
        }
    }

    private void navigateTo(String route) {
        if ("users".equals(route) && !UserSession.getInstance().isAdmin()) {
            showInfo(I18n.get("nav.access_denied.title"), I18n.get("nav.access_denied.users"));
            return;
        }

        currentRoute = route;
        applyRoleBasedNavigation();
        setActiveNavigation(route);

        pageBreadcrumbLabel.setText(breadcrumbFor(route));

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

    private void showStockEtMateriel() {
        Ui.installerStyles(contentArea.getScene());

        TabPane tabs = new TabPane();
        Tab stockTab = new Tab(I18n.get("stock.tab.stock"), creerPageStock(new StockView()));
        Tab materielTab = new Tab(I18n.get("stock.tab.materiel"), creerPageStock(new MaterielView()));
        Tab budgetTab = new Tab(I18n.get("stock.tab.budget"), creerPageStock(new DepensesView()));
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
        loadModuleView("/com/chantier/view/fxml/OuvrierView.fxml", "common.error", "nav.error.open_ouvriers");
    }

    private void showDepenses() {
        loadModuleView("/com/chantier/view/fxml/DepenseView.fxml", "common.error", "nav.error.open_depenses");
    }
    private void showBudget() {
        loadModuleView("/com/chantier/view/fxml/BudgetView.fxml", "common.error", "budget.title");
    }
    private void showChantiers() {
        loadModuleView("/com/chantier/view/fxml/ChantierView.fxml", "common.error", "nav.error.open_chantiers");
    }

    private void showRapports() {
        loadModuleView("/com/chantier/view/fxml/RapportView.fxml", "nav.rapports", "nav.error.open_rapports");
    }

    private void showPointages() {
        loadModuleView("/com/chantier/view/fxml/PointageView.fxml", "common.error", "nav.error.open_pointages");
    }

    private void showStatistics() {
        loadModuleView("/com/chantier/view/fxml/StatisticsView.fxml", "nav.statistics", "nav.error.open_statistics");
    }

    private void loadModuleView(String fxmlPath, String errorTitleKey, String errorHeaderKey) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath), I18n.bundle());
            Parent view = loader.load();
            contentArea.getChildren().setAll(view);
        } catch (IOException | RuntimeException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            applyWorkspaceDialogTheme(alert);
            alert.setTitle(I18n.get(errorTitleKey));
            alert.setHeaderText(I18n.get(errorHeaderKey));
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }

    private void setActiveNavigation(String route) {
        for (Button button : navigationLabels.keySet()) {
            boolean wasActive = button.getStyleClass().contains("nav-item-active");
            boolean willBeActive = route.equals(button.getUserData());
            NavItemParts parts = navItemParts.get(button);

            if (willBeActive) {
                if (!wasActive) {
                    button.getStyleClass().add("nav-item-active");
                }
                animateHover(button, 0, 0);
                if (parts != null) {
                    animateActiveIndicator(parts.activeIndicator(), true);
                }
            } else {
                button.getStyleClass().remove("nav-item-active");
                if (parts != null && wasActive) {
                    animateActiveIndicator(parts.activeIndicator(), false);
                } else if (parts != null) {
                    parts.activeIndicator().setOpacity(0.0);
                    parts.activeIndicator().setScaleY(0.35);
                }
            }
        }
    }

    private void animateActiveIndicator(Region indicator, boolean active) {
        FadeTransition fade = new FadeTransition(Duration.millis(200), indicator);
        fade.setToValue(active ? 1.0 : 0.0);
        fade.setInterpolator(Interpolator.EASE_BOTH);

        ScaleTransition scale = new ScaleTransition(Duration.millis(200), indicator);
        scale.setToY(active ? 1.0 : 0.35);
        scale.setInterpolator(Interpolator.EASE_BOTH);

        new ParallelTransition(fade, scale).playFromStart();
    }

    private void configureNavigationMotion() {
        for (Button button : navigationLabels.keySet()) {
            button.setOnMouseEntered(event -> {
                if (!button.getStyleClass().contains("nav-item-active") && !sidebarCollapsed) {
                    animateHover(button, 2, 0);
                }
            });
            button.setOnMouseExited(event -> animateHover(button, 0, 0));
        }
    }

    private void animateHover(Button button, double x, double y) {
        TranslateTransition transition = hoverTransitions.computeIfAbsent(button, target -> {
            TranslateTransition animation = new TranslateTransition(Duration.millis(200), target);
            animation.setInterpolator(Interpolator.EASE_BOTH);
            return animation;
        });
        transition.stop();
        transition.setToX(x);
        transition.setToY(y);
        transition.playFromStart();
    }

    private String breadcrumbFor(String route) {
        return switch (route) {
            case "users" -> I18n.get("breadcrumb.users");
            case "chantiers" -> I18n.get("breadcrumb.chantiers");
            case "ouvriers" -> I18n.get("breadcrumb.ouvriers");
            case "pointages" -> I18n.get("breadcrumb.pointages");
            case "materiaux" -> I18n.get("breadcrumb.materiaux");
            case "depenses" -> I18n.get("breadcrumb.depenses");
            case "rapports" -> I18n.get("breadcrumb.rapports");
            case "statistics" -> I18n.get("breadcrumb.statistics");
            default -> I18n.get("breadcrumb.dashboard");
        };
    }

    // =========================================================
    // DASHBOARD
    // =========================================================

    private void showDashboard() {
        cancelTask(activeDashboardTask);
        cancelTask(activeChartsTask);

        VBox loadingState = new VBox(12);
        loadingState.setAlignment(Pos.CENTER);
        loadingState.setMinHeight(360);
        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setPrefSize(44, 44);
        Label loadingLabel = new Label(I18n.get("dashboard.loading"));
        loadingLabel.getStyleClass().add("page-subtitle");
        loadingState.getChildren().addAll(spinner, loadingLabel);
        contentArea.getChildren().setAll(loadingState);

        Task<DashboardService.DashboardSnapshot> task = new Task<>() {
            @Override
            protected DashboardService.DashboardSnapshot call() throws DatabaseException {
                return dashboardService.charger();
            }
        };
        activeDashboardTask = task;

        task.setOnSucceeded(event -> {
            if (disposed || task != activeDashboardTask || !"dashboard".equals(currentRoute)) {
                return;
            }
            renderDashboardPage(task.getValue(), null);
        });

        task.setOnFailed(event -> {
            if (disposed || task != activeDashboardTask || !"dashboard".equals(currentRoute)) {
                return;
            }
            Throwable ex = task.getException();
            String message = ex == null || ex.getMessage() == null
                    ? I18n.get("dashboard.chart.error_unknown")
                    : ex.getMessage();
            renderDashboardPage(null, I18n.format("dashboard.load_error", message));
        });

        AppExecutors.submit(task);
    }

    private void renderDashboardPage(DashboardService.DashboardSnapshot data, String loadError) {
        updateNotificationBadge(data == null ? 0 : data.criticalMaterials());

        VBox page = new VBox(18);
        page.getStyleClass().add("dashboard-page");
        page.setFillWidth(true);

        String name = sessionUtilisateur == null
                ? I18n.get("dashboard.default_name")
                : sessionUtilisateur.getNom();
        String todayLabel = I18n.formatFullDate(LocalDate.now());
        Label title = new Label(I18n.format("dashboard.greeting", name));
        title.getStyleClass().add("page-title");
        Label subtitle = new Label(I18n.format("dashboard.connected_as", sessionRole, todayLabel));
        subtitle.getStyleClass().add("page-subtitle");
        VBox greetingText = new VBox(4, title, subtitle);
        HBox.setHgrow(greetingText, Priority.ALWAYS);

        Label datePill = new Label(I18n.formatShortDate(LocalDate.now()));
        datePill.getStyleClass().add("dashboard-toolbar-pill");

        Button refreshButton = new Button(I18n.get("common.refresh"));
        refreshButton.getStyleClass().add("btn-secondary");
        refreshButton.setOnAction(event -> showDashboard());

        Button reportsQuickBtn = new Button(I18n.get("dashboard.reports_btn"));
        reportsQuickBtn.getStyleClass().add("btn-ghost-detail");
        reportsQuickBtn.setOnAction(event -> navigateTo("rapports"));

        HBox greetingRow = new HBox(10, greetingText, datePill, refreshButton, reportsQuickBtn);
        greetingRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        if (loadError != null) {
            Label error = new Label(loadError);
            error.getStyleClass().addAll("inline-feedback", "feedback-danger");
            error.setWrapText(true);
            page.getChildren().add(error);
        }

        HBox metrics = new HBox(0);
        metrics.getStyleClass().add("dashboard-metrics");
        String presenceDescriptor = data == null
                ? I18n.get("dashboard.metric.assigned_workers.note")
                : presenceBadge(data);
        String alertDescriptor = data == null
                ? I18n.get("dashboard.metric.stock_watched")
                : (data.criticalMaterials() == 0
                        ? I18n.get("dashboard.metric.stock_ok")
                        : I18n.format("dashboard.metric.stock_alerts", data.criticalMaterials()));
        String alertBadgeClass = data != null && data.criticalMaterials() > 0
                ? "metric-badge-danger" : "metric-badge-amber";
        metrics.getChildren().addAll(
                metricCard(
                        I18n.get("dashboard.metric.active_sites"),
                        data == null ? "—" : Long.toString(data.activeProjects()),
                        I18n.get("dashboard.metric.active_sites.note"),
                        null
                ),
                metricDivider(),
                metricCard(
                        I18n.get("dashboard.metric.assigned_workers"),
                        data == null ? "—" : Integer.toString(data.assignedWorkers()),
                        presenceDescriptor,
                        null
                ),
                metricDivider(),
                metricCard(
                        I18n.get("dashboard.metric.total_expenses"),
                        data == null ? "—" : formatMoney(data.spent()),
                        alertDescriptor,
                        alertBadgeClass
                ),
                metricDivider(),
                budgetMetric(data)
        );

        ChartCard barresCard = construireCarteGraphique(
                I18n.get("dashboard.chart.progress.title"),
                I18n.get("dashboard.chart.progress.subtitle"),
                null, null);
        ChartCard camembertCard = construireCarteGraphique(
                I18n.get("dashboard.chart.tasks.title"),
                I18n.get("dashboard.chart.tasks.subtitle"),
                I18n.get("dashboard.chart.tasks.btn"), () -> navigateTo("statistics"));
        conteneurBarresAvancement = barresCard.body();
        conteneurCamembertStatuts = camembertCard.body();

        VBox projectPanel = buildProjectPanel(data);
        VBox expensePanel = buildExpensePanel(data);

        VBox leftColumn = new VBox(16, barresCard.card(), projectPanel);
        leftColumn.getStyleClass().add("dashboard-left-column");
        HBox.setHgrow(leftColumn, Priority.ALWAYS);
        leftColumn.setMaxWidth(Double.MAX_VALUE);

        VBox rightColumn = new VBox(16, camembertCard.card(), expensePanel);
        rightColumn.getStyleClass().add("dashboard-right-column");
        rightColumn.setMinWidth(290);
        rightColumn.setPrefWidth(340);
        rightColumn.setMaxWidth(370);

        HBox bentoColumns = new HBox(16, leftColumn, rightColumn);
        bentoColumns.getStyleClass().add("dashboard-bento-columns");
        chargerGraphiquesAsynchronement();

        VBox actionsPanel = buildQuickActions(data);
        page.getChildren().addAll(greetingRow, metrics, bentoColumns, actionsPanel);

        ScrollPane scrollPane = new ScrollPane(page);
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("dashboard-scroll");
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        contentArea.getChildren().setAll(scrollPane);
    }

    private ChartCard construireCarteGraphique(String titre, String sousTitre, String actionText, Runnable onAction) {
        VBox carte = new VBox(8);
        carte.getStyleClass().addAll("panel", "dashboard-panel", "chart-card");

        Label titreLabel = new Label(titre);
        titreLabel.getStyleClass().add("section-title");
        Label sousTitreLabel = new Label(sousTitre);
        sousTitreLabel.getStyleClass().add("metric-note");
        sousTitreLabel.setWrapText(true);

        VBox contenu = new VBox();
        contenu.getStyleClass().add("chart-card-contenu");
        contenu.setAlignment(Pos.CENTER);
        VBox.setVgrow(contenu, Priority.ALWAYS);

        carte.getChildren().addAll(titreLabel, sousTitreLabel, contenu);
        if (actionText != null && onAction != null) {
            Button detailBtn = new Button(actionText);
            detailBtn.getStyleClass().add("btn-ghost-detail");
            detailBtn.setMaxWidth(Double.MAX_VALUE);
            detailBtn.setOnAction(e -> onAction.run());
            carte.getChildren().add(detailBtn);
        }
        return new ChartCard(carte, contenu);
    }

    private void chargerGraphiquesAsynchronement() {
        if (disposed || conteneurBarresAvancement == null || conteneurCamembertStatuts == null) {
            return;
        }
        cancelTask(activeChartsTask);

        ProgressIndicator indicateurBarres = new ProgressIndicator();
        indicateurBarres.setPrefSize(44, 44);
        ProgressIndicator indicateurCamembert = new ProgressIndicator();
        indicateurCamembert.setPrefSize(44, 44);
        conteneurBarresAvancement.getChildren().setAll(indicateurBarres);
        conteneurCamembertStatuts.getChildren().setAll(indicateurCamembert);

        Task<TableauBordStatistiques> tache = statistiquesService.chargerStatistiques();
        activeChartsTask = tache;

        tache.setOnSucceeded(event -> {
            if (disposed || tache != activeChartsTask) {
                return;
            }
            afficherGraphiques(tache.getValue());
        });
        tache.setOnFailed(event -> {
            if (disposed || tache != activeChartsTask) {
                return;
            }
            afficherErreurGraphiques(tache.getException());
        });

        AppExecutors.submit(tache);
    }

    private void afficherGraphiques(TableauBordStatistiques statistiques) {
        if (statistiques == null || conteneurBarresAvancement == null || conteneurCamembertStatuts == null) {
            return;
        }

        if (statistiques.avancementsParChantier().isEmpty()) {
            conteneurBarresAvancement.getChildren().setAll(
                    messageGraphiqueVide(I18n.get("dashboard.chart.progress.empty")));
        } else {
            BarChart<String, Number> barres =
                    BarreAvancementChantiers.construire(statistiques.avancementsParChantier());
            VBox.setVgrow(barres, Priority.ALWAYS);
            conteneurBarresAvancement.getChildren().setAll(barres);
        }

        boolean aucuneTache = statistiques.repartitionParStatut().stream()
                .allMatch(repartition -> repartition.nombreTaches() == 0);
        if (aucuneTache) {
            conteneurCamembertStatuts.getChildren().setAll(
                    messageGraphiqueVide(I18n.get("dashboard.chart.tasks.empty")));
        } else {
            PieChart camembert = PieChartStatutsTaches.construire(
                    statistiques.repartitionParStatut());
            VBox.setVgrow(camembert, Priority.ALWAYS);
            conteneurCamembertStatuts.getChildren().setAll(camembert);
        }
    }

    private Label messageGraphiqueVide(String texte) {
        Label message = new Label(texte);
        message.getStyleClass().add("empty-dashboard-note");
        return message;
    }

    private void afficherErreurGraphiques(Throwable exception) {
        if (conteneurBarresAvancement == null || conteneurCamembertStatuts == null) {
            return;
        }
        String detail = exception == null || exception.getMessage() == null
                ? I18n.get("dashboard.chart.error_unknown")
                : exception.getMessage();

        Label erreurBarres = new Label(I18n.format("dashboard.chart.error", detail));
        erreurBarres.getStyleClass().addAll("inline-feedback", "feedback-danger");
        erreurBarres.setWrapText(true);
        conteneurBarresAvancement.getChildren().setAll(erreurBarres);

        Label erreurCamembert = new Label(I18n.format("dashboard.chart.error", detail));
        erreurCamembert.getStyleClass().addAll("inline-feedback", "feedback-danger");
        erreurCamembert.setWrapText(true);
        conteneurCamembertStatuts.getChildren().setAll(erreurCamembert);
    }

    private void rafraichirGraphiques() {
        boolean tableauDeBordAffiche = !disposed
                && "dashboard".equals(currentRoute)
                && conteneurBarresAvancement != null
                && conteneurCamembertStatuts != null
                && conteneurBarresAvancement.getScene() != null
                && conteneurCamembertStatuts.getScene() != null;
        if (tableauDeBordAffiche) {
            chargerGraphiquesAsynchronement();
        }
    }

    private VBox metricCard(String heading, String value, String descriptor, String badgeVariantClass) {
        VBox card = new VBox(8);
        card.getStyleClass().add("metric-card");
        Label title = new Label(heading);
        title.getStyleClass().add("metric-heading");
        Label number = new Label(value);
        number.getStyleClass().add("metric-value");
        Label badge = new Label(descriptor);
        badge.getStyleClass().addAll("metric-badge", badgeVariantClass == null ? "badge-soft" : badgeVariantClass);
        card.getChildren().addAll(title, number, badge);
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private Region metricDivider() {
        Region divider = new Region();
        divider.getStyleClass().add("dashboard-metric-divider");
        divider.setMinWidth(1);
        divider.setPrefWidth(1);
        divider.setMaxWidth(1);
        return divider;
    }

    private VBox budgetMetric(DashboardService.DashboardSnapshot data) {
        VBox card = new VBox(7);
        card.getStyleClass().add("metric-card");
        Label heading = new Label(I18n.get("dashboard.metric.total_budget"));
        heading.getStyleClass().add("metric-heading");

        BigDecimal spent = data == null || data.spent() == null ? BigDecimal.ZERO : data.spent();
        BigDecimal budget = data == null || data.budget() == null ? BigDecimal.ZERO : data.budget();
        double ratio = budget.signum() > 0 ? spent.doubleValue() / budget.doubleValue() : 0;
        double clamped = Math.max(0, Math.min(1, ratio));
        Label number = new Label(data == null ? "—" : formatMoney(budget));
        number.getStyleClass().add("metric-value");
        HBox progressLine = new HBox(8);
        progressLine.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        ProgressBar progress = new ProgressBar(clamped);
        progress.getStyleClass().add("budget-progress");
        progress.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(progress, Priority.ALWAYS);
        Label percent = new Label(data == null || budget.signum() <= 0 ? "—" : String.format(I18n.locale(), "%.0f%%", ratio * 100));
        percent.getStyleClass().add("metric-percent");
        progressLine.getChildren().addAll(progress, percent);
        Label note = new Label(data == null
                ? I18n.get("dashboard.metric.unavailable")
                : I18n.format("dashboard.metric.spent", formatMoney(spent)));
        note.getStyleClass().add("metric-note");
        card.getChildren().addAll(heading, number, progressLine, note);
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private VBox buildProjectPanel(DashboardService.DashboardSnapshot data) {
        VBox panel = new VBox(14);
        panel.getStyleClass().addAll("panel", "dashboard-panel", "projects-panel");
        HBox header = new HBox(12);
        header.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        Label title = new Label(I18n.get("dashboard.projects.title"));
        title.getStyleClass().add("section-title");
        HBox.setHgrow(title, Priority.ALWAYS);
        TextField search = new TextField();
        search.setPromptText(I18n.get("dashboard.projects.search"));
        search.getStyleClass().add("dashboard-search");
        search.setPrefWidth(170);
        ComboBox<String> filter = new ComboBox<>();
        filter.getItems().addAll("Tous", "En cours", "Planifié", "Suspendu", "Terminé");
        I18n.configureStatusCombo(filter);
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
        String[] headings = {
                I18n.get("dashboard.projects.col.site"),
                I18n.get("dashboard.projects.col.progress"),
                I18n.get("dashboard.projects.col.status"),
                I18n.get("dashboard.projects.col.workers"),
                I18n.get("dashboard.projects.col.finish"),
                ""
        };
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
            Label empty = new Label(projects.isEmpty()
                    ? I18n.get("dashboard.projects.empty_none")
                    : I18n.get("dashboard.projects.empty_filter"));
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
            Label progressTitle = new Label(I18n.get("dashboard.projects.progress_label"));
            progressTitle.getStyleClass().add("project-client");
            Label progressValue = new Label(chantier.getAvancement() + "%");
            progressValue.getStyleClass().add("project-progress-value");
            HBox.setHgrow(progressTitle, Priority.ALWAYS);
            progressLabels.getChildren().addAll(progressTitle, progressValue);
            ProgressBar progressBar = new ProgressBar(chantier.getAvancement() / 100.0);
            progressBar.getStyleClass().add("project-progress");
            progressBar.setMaxWidth(Double.MAX_VALUE);
            progressCell.getChildren().addAll(progressLabels, progressBar);

            Label status = new Label(I18n.translateStatus(chantier.getEtat()));
            status.getStyleClass().addAll("status-pill", statusStyle(chantier.getEtat()));
            Label workers = new Label(I18n.format("dashboard.projects.workers_count", item.ouvriers()));
            workers.getStyleClass().add("project-cell-text");
            Label finish = new Label(I18n.formatShortDate(chantier.getDateFinPrevue()));
            finish.getStyleClass().add("project-cell-text");
            finish.setWrapText(true);
            Button details = new Button(I18n.get("common.details"));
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
        Label title = new Label(I18n.get("dashboard.expenses.title"));
        title.getStyleClass().add("section-title");
        Label caption = new Label(I18n.get("dashboard.expenses.subtitle"));
        caption.getStyleClass().add("metric-note");

        List<DashboardService.ExpenseCategory> expenses = data == null ? List.of() : data.expenses();
        CategoryAxis categoryAxis = new CategoryAxis();
        NumberAxis amountAxis = new NumberAxis();
        amountAxis.setForceZeroInRange(true);
        AreaChart<String, Number> chart = new AreaChart<>(categoryAxis, amountAxis);
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setCreateSymbols(true);
        chart.setPrefHeight(220);
        chart.setMinHeight(190);
        categoryAxis.setLabel(null);
        amountAxis.setLabel(null);
        XYChart.Series<String, Number> expenseSeries = new XYChart.Series<>();
        expenseSeries.setName(I18n.get("dashboard.expenses.series"));
        for (DashboardService.ExpenseCategory category : expenses) {
            XYChart.Data<String, Number> point = new XYChart.Data<>(category.label(), category.amount().doubleValue());
            point.nodeProperty().addListener((observable, oldNode, node) -> {
                if (node != null) {
                    Tooltip.install(node, new Tooltip(category.label() + " : " + formatMoney(category.amount())));
                }
            });
            expenseSeries.getData().add(point);
        }
        chart.getData().add(expenseSeries);

        VBox legend = new VBox(9);
        legend.getStyleClass().add("expense-legend");
        if (expenses.isEmpty()) {
            Label empty = new Label(I18n.get("dashboard.expenses.empty"));
            empty.getStyleClass().add("empty-dashboard-note");
            legend.getChildren().add(empty);
        } else {
            for (DashboardService.ExpenseCategory category : expenses) {
                HBox line = new HBox(8);
                line.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                Label categoryName = new Label(category.label());
                categoryName.getStyleClass().add("expense-legend-label");
                Label amount = new Label(formatMoney(category.amount()));
                amount.getStyleClass().add("expense-legend-percent");
                HBox.setHgrow(categoryName, Priority.ALWAYS);
                line.getStyleClass().add("expense-detail-row");
                line.getChildren().addAll(categoryName, amount);
                legend.getChildren().add(line);
            }
        }
        panel.getChildren().addAll(title, caption);
        if (expenses.isEmpty()) {
            Label empty = new Label(I18n.get("dashboard.expenses.empty"));
            empty.getStyleClass().add("empty-dashboard-note");
            panel.getChildren().add(empty);
        } else {
            VBox.setVgrow(chart, Priority.ALWAYS);
            panel.getChildren().addAll(chart, legend);
        }
        Button manageExpenses = new Button(I18n.get("dashboard.expenses.manage"));
        manageExpenses.getStyleClass().add("btn-ghost-detail");
        manageExpenses.setMaxWidth(Double.MAX_VALUE);
        manageExpenses.setOnAction(event -> navigateTo("depenses"));
        panel.getChildren().add(manageExpenses);
        return panel;
    }

    private VBox buildQuickActions(DashboardService.DashboardSnapshot data) {
        VBox panel = new VBox(12);
        Label title = new Label(I18n.get("dashboard.actions.title"));
        title.getStyleClass().add("section-title");
        HBox cards = new HBox(12);
        cards.getStyleClass().add("quick-actions-row");
        cards.getChildren().addAll(
                quickAction("M12 8v4l3 2M22 12a10 10 0 1 1-3-7.5",
                        I18n.get("dashboard.actions.attendance.title"),
                        I18n.get("dashboard.actions.attendance.note"),
                        "action-amber", () -> openAttendanceDialog(data)),
                quickAction("M5 3h14v18l-7-4-7 4zM9 8h6M9 12h6M9 16h3",
                        I18n.get("dashboard.actions.expense.title"),
                        I18n.get("dashboard.actions.expense.note"),
                        "action-blue", () -> navigateTo("depenses")),
                quickAction("M3 7l9-4 9 4-9 4-9-4zM3 7v10l9 4 9-4V7M12 11v10",
                        I18n.get("dashboard.actions.stock.title"),
                        I18n.get("dashboard.actions.stock.note"),
                        "action-green", () -> navigateTo("materiaux")),
                quickAction("M7 3h7l5 5v13H7zM14 3v5h5M10 13h6M10 16h6",
                        I18n.get("dashboard.actions.reports.title"),
                        I18n.get("dashboard.actions.reports.note"),
                        "action-purple", () -> navigateTo("rapports"))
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
            showUserError(I18n.get("dashboard.attendance.impossible"),
                    I18n.get("dashboard.attendance.session_required"));
            return;
        }
        List<DashboardService.ProjectSummary> activeProjects = data == null ? List.of() : data.projects().stream()
                .filter(project -> project.chantier().getEtat() != null
                        && project.chantier().getEtat().equalsIgnoreCase("En cours"))
                .toList();
        if (activeProjects.isEmpty()) {
            ToastNotification.show(contentArea, I18n.get("dashboard.attendance.no_active_site"));
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(I18n.get("dashboard.attendance.title"));
        dialog.setHeaderText(I18n.get("dashboard.attendance.header"));
        ButtonType saveType = new ButtonType(I18n.get("common.save"), ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType(I18n.get("common.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, cancelType);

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
        I18n.configureStatusCombo(statusBox);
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
                showUserError(I18n.get("dashboard.attendance.load_error"), e.getMessage());
            }
        };
        projectBox.setOnAction(event -> refreshWorkers.run());
        projectBox.getSelectionModel().selectFirst();
        refreshWorkers.run();

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(12);
        form.add(new Label(I18n.get("dashboard.attendance.site")), 0, 0);
        form.add(projectBox, 1, 0);
        form.add(new Label(I18n.get("dashboard.attendance.worker")), 0, 1);
        form.add(workerBox, 1, 1);
        form.add(new Label(I18n.get("dashboard.attendance.status")), 0, 2);
        form.add(statusBox, 1, 2);
        form.add(new Label(I18n.get("dashboard.attendance.hours")), 0, 3);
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
                showUserError(I18n.get("dashboard.attendance.incomplete"),
                        I18n.get("dashboard.attendance.incomplete_msg"));
                return;
            }
            try {
                dashboardService.enregistrerPointage(worker.getIdOuvrier(), project.chantier().getIdChantier(),
                        sessionUtilisateur.getIdUser(), statusBox.getValue(), BigDecimal.valueOf(hours.getValue()));
                ToastNotification.show(contentArea, I18n.format("dashboard.attendance.saved",
                        worker.getNom() + " " + worker.getPrenom(),
                        I18n.translateStatus(statusBox.getValue())));
                showDashboard();
            } catch (DatabaseException | IllegalArgumentException e) {
                showUserError(I18n.get("dashboard.attendance.error"), e.getMessage());
            }
        }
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
        AppPreferences.applyTo(dialog);
        for (ButtonType type : dialog.getDialogPane().getButtonTypes()) {
            Node button = dialog.getDialogPane().lookupButton(type);
            if (button instanceof Button control) {
                control.getStyleClass().add(type == ButtonType.OK || type.getButtonData() == ButtonBar.ButtonData.OK_DONE
                        ? "btn-primary" : "btn-secondary");
            }
        }
    }

    private String presenceBadge(DashboardService.DashboardSnapshot data) {
        if (data.assignedWorkers() <= 0) return I18n.get("dashboard.metric.no_workers");
        int percentage = (int) Math.round(data.presentWorkers() * 100.0 / data.assignedWorkers());
        return I18n.format("dashboard.metric.present_percent", percentage);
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

    private String formatMoney(BigDecimal amount) {
        return I18n.formatMoney(amount);
    }

    private String initialsFor(String fullName) {
        if (fullName == null || fullName.isBlank()) return "?";
        String[] parts = fullName.trim().split("\\s+");
        StringBuilder initials = new StringBuilder();
        for (int i = 0; i < Math.min(2, parts.length); i++) initials.append(parts[i].charAt(0));
        return initials.toString().toUpperCase(Locale.ROOT);
    }

    // =========================================================
    // PLACEHOLDER
    // =========================================================

    private void showPlaceholder(String module) {
        VBox page = new VBox(8);
        page.getStyleClass().add("placeholder-page");

        Label title = new Label(module);
        title.getStyleClass().add("page-title");

        Label message = new Label(I18n.get("dashboard.placeholder.msg"));
        message.getStyleClass().add("page-subtitle");

        page.getChildren().addAll(title, message);
        contentArea.getChildren().setAll(page);
    }

    // =========================================================
    // GESTION DES UTILISATEURS
    // =========================================================

    private void showUtilisateurs() {
        if (!UserSession.getInstance().isAdmin()) {
            showInfo(I18n.get("nav.access_denied.title"), I18n.get("nav.access_denied.users"));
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

        workspace.getChildren().addAll(listPanel, editorPanel);
        contentArea.getChildren().setAll(workspace);

        try {
            loadRoleOptions();
            refreshUtilisateurs();
            setInformationalFeedback(I18n.get("users.feedback.select"));
        } catch (DatabaseException | SecurityException | IllegalArgumentException e) {
            showUserError(I18n.get("users.error.load"), e.getMessage());
        }
    }

    private VBox createUtilisateurListPanel() {
        VBox panel = new VBox(16);
        panel.getStyleClass().addAll("panel", "user-list-panel");

        HBox heading = new HBox(8);
        heading.getStyleClass().add("panel-heading");

        Label title = new Label(I18n.get("users.title"));
        title.getStyleClass().add("section-title");
        HBox.setHgrow(title, Priority.ALWAYS);

        Label count = new Label(I18n.get("users.badge"));
        count.getStyleClass().add("quiet-badge");
        heading.getChildren().addAll(title, count);

        HBox filters = new HBox(8);
        filters.getStyleClass().add("user-filters");

        searchField = new TextField();
        searchField.setPromptText(I18n.get("users.search"));
        searchField.getStyleClass().add("form-input");
        HBox.setHgrow(searchField, Priority.ALWAYS);

        statusFilter = new ComboBox<>(
                FXCollections.observableArrayList("Tous", "Actifs", "Inactifs")
        );
        I18n.configureStatusCombo(statusFilter);
        statusFilter.setValue("Tous");
        statusFilter.getStyleClass().add("form-input");
        statusFilter.setPrefWidth(124);

        filters.getChildren().addAll(searchField, statusFilter);

        utilisateurTable = createUtilisateurTable();
        VBox.setVgrow(utilisateurTable, Priority.ALWAYS);

        filteredUtilisateurs = new FilteredList<>(utilisateurs, utilisateur -> true);
        SortedList<Utilisateur> sortedUtilisateurs = new SortedList<>(filteredUtilisateurs);
        sortedUtilisateurs.comparatorProperty().bind(utilisateurTable.comparatorProperty());
        utilisateurTable.setItems(sortedUtilisateurs);

        searchField.textProperty().addListener((observable, oldValue, newValue) -> updateUserFilter());
        statusFilter.valueProperty().addListener((observable, oldValue, newValue) -> updateUserFilter());

        panel.getChildren().addAll(heading, filters, utilisateurTable);
        return panel;
    }

    private TableView<Utilisateur> createUtilisateurTable() {
        TableView<Utilisateur> table = new TableView<>();
        table.getStyleClass().add("data-table");
        table.setPlaceholder(new Label(I18n.get("users.empty")));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setFixedCellSize(40);

        TableColumn<Utilisateur, String> nameColumn = new TableColumn<>(I18n.get("users.col.name"));
        nameColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getNom()));

        TableColumn<Utilisateur, String> loginColumn = new TableColumn<>(I18n.get("users.col.login"));
        loginColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getLogin()));

        TableColumn<Utilisateur, String> roleColumn = new TableColumn<>(I18n.get("users.col.role"));
        roleColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                roleNames.getOrDefault(cell.getValue().getIdRole(), I18n.get("common.unknown"))
        ));

        TableColumn<Utilisateur, String> statusColumn = new TableColumn<>(I18n.get("users.col.status"));
        statusColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                cell.getValue().isActif() ? "Actif" : "Inactif"
        ));

        statusColumn.setCellFactory(column -> new TableCell<>() {
            private final Label statusPill = new Label();

            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                } else {
                    statusPill.setText(I18n.translateStatus(status));
                    statusPill.getStyleClass().setAll(
                            "status-pill",
                            "Actif".equals(status) ? "status-active" : "status-inactive"
                    );
                    setGraphic(statusPill);
                }
            }
        });

        nameColumn.setPrefWidth(145);
        loginColumn.setPrefWidth(120);
        roleColumn.setPrefWidth(120);
        statusColumn.setPrefWidth(88);

        table.getColumns().addAll(List.of(nameColumn, loginColumn, roleColumn, statusColumn));

        table.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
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
        ToastNotification.show(utilisateurTable, I18n.format("users.details",
                utilisateur.getNom(),
                utilisateur.getLogin(),
                roleNames.getOrDefault(utilisateur.getIdRole(), I18n.get("common.unknown")),
                I18n.translateStatus(utilisateur.isActif() ? "Actif" : "Inactif")));
    }

    private VBox createUtilisateurEditor() {
        VBox editor = new VBox(16);
        editor.getStyleClass().addAll("panel", "user-editor-panel");

        HBox heading = new HBox(8);
        heading.getStyleClass().add("panel-heading");

        formModeLabel = new Label(I18n.get("users.form.new"));
        formModeLabel.getStyleClass().add("section-title");
        HBox.setHgrow(formModeLabel, Priority.ALWAYS);

        Button clearButton = new Button(I18n.get("common.clear"));
        clearButton.getStyleClass().add("btn-secondary");
        clearButton.setOnAction(event -> clearForm());
        heading.getChildren().addAll(formModeLabel, clearButton);

        nomField = textInput(I18n.get("users.form.name_prompt"));
        loginField = textInput(I18n.get("users.form.login_prompt"));

        passwordField = new PasswordField();
        passwordField.setPromptText(I18n.get("users.form.password_required"));
        passwordField.getStyleClass().add("form-input");

        roleBox = new ComboBox<>();
        roleBox.setPromptText(I18n.get("users.form.role_prompt"));
        roleBox.getStyleClass().add("form-input");
        roleBox.setMaxWidth(Double.MAX_VALUE);

        actifCheckBox = new CheckBox(I18n.get("users.form.active"));
        actifCheckBox.setSelected(true);

        VBox fields = new VBox(
                16,
                fieldGroup(I18n.get("users.form.name"), nomField),
                fieldGroup(I18n.get("users.form.login"), loginField),
                fieldGroup(I18n.get("users.form.password"), passwordField),
                fieldGroup(I18n.get("users.form.role"), roleBox),
                actifCheckBox
        );
        fields.getStyleClass().add("editor-fields");

        saveButton = new Button(I18n.get("common.create"));
        saveButton.getStyleClass().add("btn-primary");
        saveButton.setMaxWidth(Double.MAX_VALUE);
        saveButton.setOnAction(event -> saveUtilisateur());

        deleteButton = new Button(I18n.get("common.delete"));
        deleteButton.getStyleClass().add("btn-danger-ghost");
        deleteButton.setMaxWidth(Double.MAX_VALUE);
        deleteButton.setDisable(true);
        deleteButton.setOnAction(event -> deleteUtilisateur());

        HBox actions = new HBox(8, saveButton, deleteButton);
        HBox.setHgrow(saveButton, Priority.ALWAYS);
        HBox.setHgrow(deleteButton, Priority.ALWAYS);

        statusLabel = new Label();
        statusLabel.setWrapText(true);
        statusLabel.getStyleClass().add("inline-feedback");

        editor.getChildren().addAll(heading, fields, actions, statusLabel);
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
        roleBox.setItems(FXCollections.observableArrayList(roles));
    }

    private void refreshUtilisateurs() throws DatabaseException {
        utilisateurs.setAll(utilisateurService.listerTous());
        updateUserFilter();
    }

    private void updateUserFilter() {
        if (filteredUtilisateurs == null || searchField == null || statusFilter == null) {
            return;
        }

        String query = searchField.getText().trim().toLowerCase(Locale.ROOT);
        String status = statusFilter.getValue();

        filteredUtilisateurs.setPredicate(utilisateur -> {
            boolean matchesStatus = "Actifs".equals(status)
                    ? utilisateur.isActif()
                    : !"Inactifs".equals(status) || !utilisateur.isActif();

            String role = roleNames.getOrDefault(
                    utilisateur.getIdRole(), I18n.get("common.unknown")
            ).toLowerCase(Locale.ROOT);

            boolean matchesQuery = query.isEmpty()
                    || utilisateur.getNom().toLowerCase(Locale.ROOT).contains(query)
                    || utilisateur.getLogin().toLowerCase(Locale.ROOT).contains(query)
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
                setFormFeedback(I18n.get("users.feedback.created"), true);
            } else {
                utilisateur.setIdUser(selectedUtilisateur.getIdUser());
                if (passwordField.getText().isEmpty()) {
                    utilisateur.setMotDePasseHash(selectedUtilisateur.getMotDePasseHash());
                }
                if (utilisateurService.modifier(utilisateur)) {
                    refreshUtilisateurs();
                    clearForm();
                    setFormFeedback(I18n.get("users.feedback.updated"), true);
                } else {
                    setFormFeedback(I18n.get("users.feedback.none_updated"), false);
                }
            }
        } catch (DatabaseException | SecurityException | IllegalArgumentException e) {
            showUserError(I18n.get(creating ? "users.error.create" : "users.error.update"), e.getMessage());
        }
    }

    private void deleteUtilisateur() {
        if (!UserSession.getInstance().isAdmin()) {
            showUserError(I18n.get("nav.access_denied.title"), I18n.get("users.error.delete_admin"));
            return;
        }
        if (selectedUtilisateur == null) {
            showUserError(I18n.get("users.error.delete"), I18n.get("users.error.delete_none"));
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        applyWorkspaceDialogTheme(confirmation);
        confirmation.setTitle(I18n.get("users.delete.title"));
        confirmation.setHeaderText(I18n.get("users.delete.header"));
        confirmation.setContentText(I18n.format("users.delete.confirm", selectedUtilisateur.getLogin()));

        Optional<ButtonType> answer = confirmation.showAndWait();
        if (answer.isEmpty() || answer.get() != ButtonType.OK) {
            return;
        }

        try {
            if (utilisateurService.supprimer(selectedUtilisateur.getIdUser())) {
                refreshUtilisateurs();
                clearForm();
                setFormFeedback(I18n.get("users.feedback.deleted"), true);
            } else {
                setFormFeedback(I18n.get("users.feedback.none_deleted"), false);
            }
        } catch (DatabaseException | SecurityException | IllegalArgumentException e) {
            showUserError(I18n.get("users.error.delete"), e.getMessage());
        }
    }

    private boolean validateForm(boolean passwordRequired) {
        clearInvalidFormFields();
        if (nomField.getText().isBlank()) {
            invalidField(nomField);
            showUserError(I18n.get("users.error.incomplete"), I18n.get("users.error.name_required"));
            return false;
        }
        if (loginField.getText().isBlank()) {
            invalidField(loginField);
            showUserError(I18n.get("users.error.incomplete"), I18n.get("users.error.login_required"));
            return false;
        }
        if (passwordRequired && passwordField.getText().isBlank()) {
            invalidField(passwordField);
            showUserError(I18n.get("users.error.incomplete"), I18n.get("users.error.password_required"));
            return false;
        }
        if (roleBox.getValue() == null) {
            invalidField(roleBox);
            showUserError(I18n.get("users.error.role_missing_title"), I18n.get("users.error.role_missing"));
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
        formModeLabel.setText(I18n.get("users.form.edit"));
        saveButton.setText(I18n.get("common.save"));
        deleteButton.setDisable(false);

        nomField.setText(utilisateur.getNom());
        loginField.setText(utilisateur.getLogin());
        passwordField.clear();
        passwordField.setPromptText(I18n.get("users.form.password_keep"));
        actifCheckBox.setSelected(utilisateur.isActif());

        roleBox.getItems().stream()
                .filter(role -> role.id() == utilisateur.getIdRole())
                .findFirst()
                .ifPresent(roleBox::setValue);

        setInformationalFeedback(I18n.get("users.form.password_hint"));
    }

    private void clearForm() {
        selectedUtilisateur = null;
        if (utilisateurTable != null) {
            utilisateurTable.getSelectionModel().clearSelection();
        }
        nomField.clear();
        loginField.clear();
        passwordField.clear();
        passwordField.setPromptText(I18n.get("users.form.password_required"));
        roleBox.getSelectionModel().clearSelection();
        clearInvalidFormFields();
        actifCheckBox.setSelected(true);

        formModeLabel.setText(I18n.get("users.form.new"));
        saveButton.setText(I18n.get("common.create"));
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

    private void setFormFeedback(String message, boolean success) {
        if (statusLabel == null) return;
        statusLabel.setText(message);
        statusLabel.getStyleClass().removeAll("feedback-success", "feedback-danger", "feedback-info");
        if (!message.isEmpty()) {
            statusLabel.getStyleClass().add(success ? "feedback-success" : "feedback-danger");
            if (success) ToastNotification.show(statusLabel, message);
        }
    }

    private void setInformationalFeedback(String message) {
        if (statusLabel == null) return;
        statusLabel.setText(message);
        statusLabel.getStyleClass().removeAll("feedback-success", "feedback-danger", "feedback-info");
        if (!message.isEmpty()) {
            statusLabel.getStyleClass().add("feedback-info");
        }
    }

    private void applyRoleBasedNavigation() {
        boolean admin = UserSession.getInstance().isAdmin();
        userNavigationButton.setVisible(admin);
        userNavigationButton.setManaged(admin);
        administrationSectionLabel.setVisible(admin && !sidebarCollapsed);
        administrationSectionLabel.setManaged(admin && !sidebarCollapsed);
    }

    private void showUserError(String title, String message) {
        String details = message == null || message.isBlank()
                ? I18n.get("users.error.generic")
                : message;
        setFormFeedback(title + " : " + details, false);
        Alert alert = new Alert(Alert.AlertType.ERROR);
        applyWorkspaceDialogTheme(alert);
        alert.setTitle(I18n.get("users.title"));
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
