package com.chantier.util;

import javafx.geometry.NodeOrientation;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.text.Font;
import javafx.stage.Window;

import java.io.InputStream;
import java.net.URL;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.prefs.Preferences;

/**
 * Centralised user preferences for appearance theme (Dark / Light),
 * UI language (French / English), and bundled Orbit typography.
 */
public final class AppPreferences {

    public enum Theme {
        DARK,
        LIGHT
    }

    public enum Language {
        FR("fr", "FR", "Français", NodeOrientation.LEFT_TO_RIGHT),
        EN("en", "EN", "English", NodeOrientation.LEFT_TO_RIGHT);

        private final String code;
        private final String shortLabel;
        private final String displayName;
        private final NodeOrientation orientation;
        private final Locale locale;

        Language(String code, String shortLabel, String displayName, NodeOrientation orientation) {
            this.code = code;
            this.shortLabel = shortLabel;
            this.displayName = displayName;
            this.orientation = orientation;
            this.locale = Locale.forLanguageTag(code);
        }

        public String code() {
            return code;
        }

        public String shortLabel() {
            return shortLabel;
        }

        public String displayName() {
            return displayName;
        }

        public NodeOrientation orientation() {
            return orientation;
        }

        public Locale locale() {
            return locale;
        }

        public static Language fromCode(String code) {
            if ("en".equalsIgnoreCase(code)) {
                return EN;
            }
            return FR;
        }
    }

    public static final String LIGHT_STYLE_CLASS = "theme-light";
    private static final String PREF_THEME = "ui.theme";
    private static final String PREF_LANGUAGE = "ui.language";
    private static final String PREF_SIDEBAR_COLLAPSED = "ui.sidebar.collapsed";
    private static final Preferences PREFS = Preferences.userNodeForPackage(AppPreferences.class);
    private static final List<String> BUNDLED_FONTS = List.of(
            "/fonts/PlusJakartaSans-Regular.ttf",
            "/fonts/PlusJakartaSans-Medium.ttf",
            "/fonts/PlusJakartaSans-SemiBold.ttf",
            "/fonts/PlusJakartaSans-Bold.ttf",
            "/fonts/JetBrainsMono-Regular.ttf",
            "/fonts/JetBrainsMono-Medium.ttf",
            "/fonts/JetBrainsMono-SemiBold.ttf",
            "/fonts/JetBrainsMono-Bold.ttf"
    );

    private static Theme currentTheme = loadTheme();
    private static Language currentLanguage = loadLanguage();
    private static boolean sidebarCollapsed = PREFS.getBoolean(PREF_SIDEBAR_COLLAPSED, false);
    private static boolean fontsLoaded;
    private static final List<Runnable> THEME_LISTENERS = new CopyOnWriteArrayList<>();

    private AppPreferences() {
    }

    private static Theme loadTheme() {
        String stored = PREFS.get(PREF_THEME, Theme.DARK.name());
        return Theme.LIGHT.name().equalsIgnoreCase(stored) ? Theme.LIGHT : Theme.DARK;
    }

    private static Language loadLanguage() {
        return Language.fromCode(PREFS.get(PREF_LANGUAGE, Language.FR.code()));
    }

    public static void ensureFontsLoaded() {
        if (fontsLoaded) {
            return;
        }
        fontsLoaded = true;
        for (String path : BUNDLED_FONTS) {
            try (InputStream stream = AppPreferences.class.getResourceAsStream(path)) {
                if (stream != null) {
                    Font.loadFont(stream, 13);
                }
            } catch (Exception ignored) {
                // Fall back to system monospace font when unavailable.
            }
        }
    }

    public static Theme getTheme() {
        return currentTheme;
    }

    public static boolean isLightTheme() {
        return currentTheme == Theme.LIGHT;
    }

    public static Language getLanguage() {
        return currentLanguage;
    }

    public static boolean isEnglish() {
        return currentLanguage == Language.EN;
    }

    public static Locale getLocale() {
        return currentLanguage.locale();
    }

    public static NodeOrientation getNodeOrientation() {
        return currentLanguage.orientation();
    }

    public static void setTheme(Theme theme) {
        Objects.requireNonNull(theme, "theme");
        if (currentTheme == theme) {
            return;
        }
        currentTheme = theme;
        PREFS.put(PREF_THEME, theme.name());
        applyToAllWindows();
        for (Runnable listener : THEME_LISTENERS) {
            listener.run();
        }
    }

    public static void toggleTheme() {
        setTheme(isLightTheme() ? Theme.DARK : Theme.LIGHT);
    }

    public static void setLanguage(Language language) {
        Objects.requireNonNull(language, "language");
        if (currentLanguage == language) {
            return;
        }
        currentLanguage = language;
        PREFS.put(PREF_LANGUAGE, language.code());
        Locale.setDefault(language.locale());
        applyToAllWindows();
    }

    public static void toggleLanguage() {
        setLanguage(isEnglish() ? Language.FR : Language.EN);
    }

    public static boolean isSidebarCollapsed() {
        return sidebarCollapsed;
    }

    public static void setSidebarCollapsed(boolean collapsed) {
        if (sidebarCollapsed == collapsed) {
            return;
        }
        sidebarCollapsed = collapsed;
        PREFS.putBoolean(PREF_SIDEBAR_COLLAPSED, collapsed);
    }

    public static void addThemeListener(Runnable listener) {
        if (listener != null && !THEME_LISTENERS.contains(listener)) {
            THEME_LISTENERS.add(listener);
        }
    }

    public static void removeThemeListener(Runnable listener) {
        THEME_LISTENERS.remove(listener);
    }

    public static void applyTo(Scene scene) {
        if (scene == null) {
            return;
        }
        ensureFontsLoaded();
        ensureStylesheet(scene.getStylesheets());
        scene.setNodeOrientation(getNodeOrientation());
        Parent root = scene.getRoot();
        if (root != null) {
            applyThemeClass(root);
        }
    }

    public static void applyTo(Dialog<?> dialog) {
        if (dialog == null) {
            return;
        }
        ensureFontsLoaded();
        DialogPane pane = dialog.getDialogPane();
        if (pane != null) {
            ensureStylesheet(pane.getStylesheets());
            applyThemeClass(pane);
            pane.setNodeOrientation(getNodeOrientation());
        }
    }

    public static void applyTo(ContextMenu menu) {
        if (menu == null) {
            return;
        }
        if (isLightTheme()) {
            if (!menu.getStyleClass().contains(LIGHT_STYLE_CLASS)) {
                menu.getStyleClass().add(LIGHT_STYLE_CLASS);
            }
        } else {
            menu.getStyleClass().remove(LIGHT_STYLE_CLASS);
        }
        if (menu.getScene() != null) {
            applyTo(menu.getScene());
        }
    }

    public static void applyThemeClass(Node node) {
        if (node == null) {
            return;
        }
        if (isLightTheme()) {
            if (!node.getStyleClass().contains(LIGHT_STYLE_CLASS)) {
                node.getStyleClass().add(LIGHT_STYLE_CLASS);
            }
        } else {
            node.getStyleClass().remove(LIGHT_STYLE_CLASS);
        }
    }

    public static void applyToAllWindows() {
        for (Window window : Window.getWindows()) {
            if (window.getScene() != null) {
                applyTo(window.getScene());
            }
        }
    }

    public static void ensureStylesheet(List<String> stylesheets) {
        if (stylesheets == null) {
            return;
        }
        URL css = AppPreferences.class.getResource("/css/style.css");
        if (css != null) {
            String url = css.toExternalForm();
            if (!stylesheets.contains(url)) {
                stylesheets.add(url);
            }
        }
    }
}
