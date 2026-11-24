package com.chantier.stock.view;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import java.net.URL;
import java.util.Optional;

/** Utilitaires de dialogue + style compatible avec le CSS JavaFX commun, sans dupliquer le style commun sur la scène. */
public final class Ui {
    private Ui() {}

    public static void installerStyles(Scene scene) {
        if (scene != null) {
            URL moduleCss = Ui.class.getResource("/css/stock-budget.css");
            if (moduleCss != null && !scene.getStylesheets().contains(moduleCss.toExternalForm())) {
                scene.getStylesheets().add(moduleCss.toExternalForm());
            }
        }
    }

    private static void ajouterStyles(javafx.collections.ObservableList<String> styles) {
        for (String resource : new String[]{"/css/style.css", "/css/stock-budget.css"}) {
            URL url = Ui.class.getResource(resource);
            if (url != null && !styles.contains(url.toExternalForm())) {
                styles.add(url.toExternalForm());
            }
        }
    }

    private static void styliser(Dialog<?> dialog) {
        ajouterStyles(dialog.getDialogPane().getStylesheets());
        dialog.getDialogPane().getStyleClass().add("panel");
        for (ButtonType bt : dialog.getDialogPane().getButtonTypes()) {
            javafx.scene.Node n=dialog.getDialogPane().lookupButton(bt);
            if (n instanceof Button b) {
                b.getStyleClass().add(bt == ButtonType.OK ? "btn-primary" : "btn-secondary");
            }
        }
    }

    public static void erreur(Throwable ex) {
        Alert a = new Alert(Alert.AlertType.ERROR);
        a.setTitle("Erreur");
        a.setHeaderText("Opération impossible");
        String text = ex.getMessage() == null ? ex.toString() : ex.getMessage();
        a.setContentText(text);
        styliser(a);
        a.showAndWait();
    }

    public static void info(String message) {
        Alert a = new Alert(Alert.AlertType.INFORMATION,message,ButtonType.OK);
        a.setTitle("Information");
        a.setHeaderText(null);
        styliser(a);
        a.showAndWait();
    }

    public static boolean confirmer(String message) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION,message,ButtonType.OK,ButtonType.CANCEL);
        a.setTitle("Confirmation");
        a.setHeaderText("Confirmation requise");
        styliser(a);
        return a.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK;
    }

    public static Integer demanderEntier(String titre,String message) {
        TextInputDialog d = new TextInputDialog();
        d.setTitle(titre);
        d.setHeaderText(message);
        d.getEditor().getStyleClass().add("form-input");
        styliser(d);
        Optional<String> resultat=d.showAndWait();
        if(resultat.isEmpty()) return null;
        try { return Integer.valueOf(resultat.get().trim()); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Saisir un identifiant numérique valide."); }
    }

    public static String[] formulaire(String titre,String[] noms,String[] valeurs) {
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle(titre);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK,ButtonType.CANCEL);
        GridPane g=new GridPane(); g.setHgap(12); g.setVgap(12); g.setPadding(new Insets(16));
        TextField[] champs=new TextField[noms.length];
        for(int i=0;i<noms.length;i++) {
            Label l=new Label(noms[i]); l.getStyleClass().add("field-label");
            champs[i]=new TextField(valeurs==null?"":valeurs[i]);
            champs[i].getStyleClass().add("form-input");
            champs[i].setPrefWidth(230);
            g.addRow(i,l,champs[i]);
        }
        d.getDialogPane().setContent(g);
        styliser(d);
        if(d.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK) return null;
        String[] resultat=new String[noms.length];
        for(int i=0;i<noms.length;i++) resultat[i]=champs[i].getText().trim();
        return resultat;
    }

    public static Label titre(String texte) {
        Label l=new Label(texte); l.getStyleClass().add("page-title"); return l;
    }
    public static Label sousTitre(String texte) {
        Label l=new Label(texte); l.getStyleClass().add("page-subtitle"); return l;
    }
    public static Label labelChamp(String texte) {
        Label l=new Label(texte); l.getStyleClass().add("field-label"); return l;
    }
    public static void input(Control control) {
        control.getStyleClass().add("form-input");
    }
    public static void button(Button b,String classe) {
        b.getStyleClass().add(classe);
    }
}
