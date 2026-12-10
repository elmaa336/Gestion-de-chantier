package com.chantier.stock.view;

import javafx.scene.control.*;
import javafx.stage.FileChooser;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Export CSV des lignes actuellement affichées, avec leurs filtres et leur tri. */
final class ExportRapport {
    private ExportRapport() {}
    static <T> Button bouton(TableView<T> table, String nom) {
        Button bouton = new Button("Exporter CSV");
        Ui.button(bouton,"btn-secondary");
        bouton.setOnAction(e -> {
            FileChooser choix = new FileChooser();
            choix.setTitle("Exporter le rapport");
            choix.setInitialFileName(nom+".csv");
            choix.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV (*.csv)","*.csv"));
            var fichier=choix.showSaveDialog(table.getScene().getWindow());
            if(fichier==null)return;
            try {
                List<String> lignes=new ArrayList<>();
                var colonnes=table.getVisibleLeafColumns();
                lignes.add(String.join(";",colonnes.stream().map(c->cellule(c.getText())).toList()));
                for(T ligne:table.getItems()) {
                    List<String> valeurs=new ArrayList<>();
                    for(var colonne:colonnes) {
                        Object valeur=colonne.getCellData(ligne);
                        valeurs.add(cellule(valeur==null?"":valeur.toString()));
                    }
                    lignes.add(String.join(";",valeurs));
                }
                Files.writeString(fichier.toPath(),"\uFEFF"+String.join("\r\n",lignes)+"\r\n",StandardCharsets.UTF_8);
                Ui.info("Rapport exporté : "+table.getItems().size()+" ligne(s).");
            } catch(Exception ex) { Ui.erreur(ex); }
        });
        return bouton;
    }
    private static String cellule(String valeur) {
        if(valeur.stripLeading().matches("(?s)^[=+@-].*") && !valeur.matches("-?[0-9]+([.,][0-9]+)?")) valeur="'"+valeur;
        return "\""+valeur.replace("\"","\"\"")+"\"";
    }
}
