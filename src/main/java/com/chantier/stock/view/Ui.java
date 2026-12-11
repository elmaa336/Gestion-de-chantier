package com.chantier.stock.view;

import com.chantier.util.AppPreferences;
import com.chantier.util.I18n;
import com.chantier.view.ToastNotification;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Control;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.GridPane;

import java.util.Optional;

public final class Ui {
    private Ui() {}

    public static void installerStyles(Scene scene) {
        if (scene != null) {
            AppPreferences.applyTo(scene);
        }
    }

    private static void styliser(Dialog<?> dialog) {
        AppPreferences.applyTo(dialog);
        dialog.getDialogPane().getStyleClass().add("panel");
        for (ButtonType bt : dialog.getDialogPane().getButtonTypes()) {
            Node n = dialog.getDialogPane().lookupButton(bt);
            if (n instanceof Button b) {
                b.getStyleClass().add(
                        bt == ButtonType.OK || bt.getButtonData() == ButtonBar.ButtonData.OK_DONE
                                ? "btn-primary" : "btn-secondary");
            }
        }
    }

    public static void erreur(Throwable ex) {
        Alert a = new Alert(Alert.AlertType.ERROR);
        a.setTitle(I18n.get("common.error"));
        a.setHeaderText(I18n.get("ui.error.header"));
        String text = ex.getMessage() == null ? ex.toString() : ex.getMessage();
        a.setContentText(text);
        styliser(a);
        a.showAndWait();
    }

    public static void info(String message) {
        ToastNotification.show(message);
    }

    public static boolean confirmer(String message) {
        ButtonType ok = new ButtonType(I18n.get("common.delete"), ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType(I18n.get("common.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, message, ok, cancel);
        a.setTitle(I18n.get("common.confirmation"));
        a.setHeaderText(I18n.get("common.confirmation_required"));
        styliser(a);
        return a.showAndWait().orElse(cancel) == ok;
    }

    public static Integer demanderEntier(String titre, String message) {
        TextInputDialog d = new TextInputDialog();
        d.setTitle(titre);
        d.setHeaderText(message);
        d.getEditor().getStyleClass().add("form-input");
        styliser(d);
        Optional<String> resultat = d.showAndWait();
        if (resultat.isEmpty()) return null;
        try {
            return Integer.valueOf(resultat.get().trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(I18n.get("ui.error.invalid_int"));
        }
    }

    public static String[] formulaire(String titre, String[] noms, String[] valeurs) {
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle(titre);
        ButtonType okType = new ButtonType(I18n.get("common.save"), ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType(I18n.get("common.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
        d.getDialogPane().getButtonTypes().addAll(okType, cancelType);
        GridPane g = new GridPane();
        g.setHgap(12);
        g.setVgap(12);
        g.setPadding(new Insets(16));
        TextField[] champs = new TextField[noms.length];
        for (int i = 0; i < noms.length; i++) {
            Label l = new Label(noms[i]);
            l.getStyleClass().add("field-label");
            champs[i] = new TextField(valeurs == null ? "" : valeurs[i]);
            champs[i].getStyleClass().add("form-input");
            champs[i].setPrefWidth(230);
            g.addRow(i, l, champs[i]);
        }
        d.getDialogPane().setContent(g);
        styliser(d);
        if (d.showAndWait().orElse(cancelType) != okType) return null;
        String[] resultat = new String[noms.length];
        for (int i = 0; i < noms.length; i++) resultat[i] = champs[i].getText().trim();
        return resultat;
    }

    public static Label titre(String texte) {
        Label l = new Label(texte);
        l.getStyleClass().add("page-title");
        return l;
    }

    public static Label sousTitre(String texte) {
        Label l = new Label(texte);
        l.getStyleClass().add("page-subtitle");
        return l;
    }

    public static Label labelChamp(String texte) {
        Label l = new Label(texte);
        l.getStyleClass().add("field-label");
        return l;
    }

    public static void input(Control control) {
        control.getStyleClass().add("form-input");
    }

    public static void button(Button b, String classe) {
        b.getStyleClass().add(classe);
    }
}
