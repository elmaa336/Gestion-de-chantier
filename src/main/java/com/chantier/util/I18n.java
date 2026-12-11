package com.chantier.util;

import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.util.StringConverter;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/**
 * Internationalisation helper backed by UTF-8 resource bundles
 * ({@code i18n/messages_fr.properties} and {@code i18n/messages_en.properties}).
 */
public final class I18n {

    private static final String BUNDLE_BASE_NAME = "i18n.messages";
    private static final ResourceBundle.Control NO_FALLBACK_CONTROL =
            ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES);

    private I18n() {
    }

    public static ResourceBundle bundle() {
        Locale locale = AppPreferences.getLocale();
        try {
            return ResourceBundle.getBundle(BUNDLE_BASE_NAME, locale, NO_FALLBACK_CONTROL);
        } catch (MissingResourceException ignored) {
            return ResourceBundle.getBundle(BUNDLE_BASE_NAME, Locale.FRENCH);
        }
    }

    public static Locale locale() {
        return AppPreferences.getLocale();
    }

    public static String get(String key) {
        if (key == null || key.isBlank()) {
            return "";
        }
        try {
            return bundle().getString(key);
        } catch (MissingResourceException ignored) {
            return key;
        }
    }

    public static String format(String key, Object... args) {
        String pattern = get(key);
        if (args == null || args.length == 0) {
            return pattern;
        }
        String result = pattern;
        for (int i = 0; i < args.length; i++) {
            String replacement = args[i] == null ? "" : String.valueOf(args[i]);
            result = result.replace("{" + i + "}", replacement);
        }
        return result;
    }

    public static String currencyUnit() {
        return get("common.currency");
    }

    public static String formatMoney(java.math.BigDecimal amount) {
        NumberFormat fmt = NumberFormat.getNumberInstance(locale());
        fmt.setMaximumFractionDigits(0);
        fmt.setMinimumFractionDigits(0);
        return fmt.format(amount == null ? java.math.BigDecimal.ZERO : amount) + " " + currencyUnit();
    }

    public static String formatDecimalMoney(java.math.BigDecimal amount) {
        NumberFormat fmt = NumberFormat.getNumberInstance(locale());
        fmt.setMaximumFractionDigits(2);
        fmt.setMinimumFractionDigits(2);
        return fmt.format(amount == null ? java.math.BigDecimal.ZERO : amount) + " " + currencyUnit();
    }

    public static String formatDate(LocalDate date) {
        if (date == null) {
            return "—";
        }
        return date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy", locale()));
    }

    public static String formatShortDate(LocalDate date) {
        if (date == null) {
            return get("common.tbd");
        }
        return date.format(DateTimeFormatter.ofPattern("d MMM yyyy", locale()));
    }

    public static String formatFullDate(LocalDate date) {
        if (date == null) {
            return "";
        }
        String formatted = date.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", locale()));
        if (!formatted.isEmpty()) {
            return formatted.substring(0, 1).toUpperCase(locale()) + formatted.substring(1);
        }
        return formatted;
    }

    /**
     * Translates canonical database status / filter values into the active UI language
     * while preserving canonical values underneath for SQL queries and filters.
     */
    public static String translateStatus(String canonical) {
        if (canonical == null) {
            return get("status.unknown");
        }
        String normalized = canonical.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "tous" -> get("status.all");
            case "en cours" -> get("status.in_progress");
            case "planifié", "planifie" -> get("status.planned");
            case "suspendu" -> get("status.suspended");
            case "terminé", "termine" -> get("status.completed");
            case "terminée", "terminee" -> get("status.completed_f");
            case "annulé", "annule" -> get("status.cancelled");
            case "a faire", "à faire" -> get("status.todo");
            case "en retard" -> get("status.late");
            case "actif" -> get("status.active");
            case "actifs" -> get("status.active_plural");
            case "inactif" -> get("status.inactive");
            case "inactifs" -> get("status.inactive_plural");
            case "present", "présent" -> get("status.present");
            case "absent" -> get("status.absent");
            case "retard" -> get("status.delay");
            case "entree" -> get("stock.type.in");
            case "sortie" -> get("stock.type.out");
            case "oui" -> get("common.yes");
            case "non" -> get("common.no");
            case "normal" -> get("stock.status.normal");
            case "stock faible" -> get("stock.status.low");
            case "inconnu" -> get("status.unknown");
            default -> canonical;
        };
    }

    /** Configures a String ComboBox to keep canonical values while rendering translated labels. */
    public static void configureStatusCombo(ComboBox<String> comboBox) {
        if (comboBox == null) {
            return;
        }
        comboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(String value) {
                return value == null ? "" : translateStatus(value);
            }

            @Override
            public String fromString(String string) {
                return string;
            }
        });
        comboBox.setCellFactory(listView -> new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : translateStatus(item));
            }
        });
    }
}
