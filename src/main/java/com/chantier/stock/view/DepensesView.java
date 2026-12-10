package com.chantier.stock.view;

import com.chantier.stock.controller.DepenseController;
import com.chantier.util.SessionManager;
import com.chantier.util.UserSession;
import com.chantier.model.Utilisateur;
import com.chantier.stock.model.*;
import com.chantier.view.TableContextMenuSupport;
import com.chantier.view.ToastNotification;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;

public class DepensesView extends VBox {
    private final DepenseController controller=new DepenseController();
    private final TableView<Depense> tableau=new TableView<>();
    private final javafx.collections.ObservableList<Depense> depenses=FXCollections.observableArrayList();
    private final TextField recherche=new TextField();
    private final ComboBox<Choix> chantiers=new ComboBox<>();
    private final Label prevu=new Label("—");
    private final Label consomme=new Label("—");
    private final Label restant=new Label("—");
    private final Label etatBudget=new Label("Sélectionner un chantier");

    public DepensesView() {
        getStyleClass().addAll("stock-page","dashboard-page");
        VBox titres=new VBox(5,Ui.titre("Dépenses et budget"),
            Ui.sousTitre("Suivi financier par chantier et répartition des charges"));
        Ui.input(chantiers);
        chantiers.setPrefWidth(330);
        HBox choix=new HBox(12,Ui.labelChamp("Chantier :"),chantiers);
        choix.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        HBox indicateurs=new HBox(12,carte("Budget prévu",prevu),carte("Dépenses cumulées",consomme),carte("Budget restant",restant));
        indicateurs.getStyleClass().add("summary-row");
        indicateurs.getChildren().forEach(n->HBox.setHgrow(n,Priority.ALWAYS));
        etatBudget.getStyleClass().addAll("status-pill","status-inactive");

        tableau.getColumns().addAll(List.of(col("ID",d->""+d.id()),col("Date",d->d.date().toString()),
            col("Catégorie",d->""+d.idCategorie()),col("Libellé",Depense::libelle),
            col("Montant (DH)",d->d.montant().toPlainString())));
        tableau.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tableau.getStyleClass().add("data-table");
        tableau.setMinHeight(400);
        recherche.setPromptText("Rechercher dans les dépenses…");Ui.input(recherche);
        TableContextMenuSupport.installSearch(tableau,recherche,depenses,
            d->d.libelle()+" "+d.idCategorie()+" "+d.date()+" "+d.montant());
        TableContextMenuSupport.install(
            tableau,
            depense -> Ui.info("Dépense : " + depense.libelle()
                + "\nMontant : " + depense.montant() + " DH"
                + "\nDate : " + depense.date()
                + "\nCatégorie : " + depense.idCategorie()
                + "\nRéférence facture : "
                + (depense.refFacture() == null || depense.refFacture().isBlank()
                        ? "—" : depense.refFacture())),
            this::formulaire,
            depense -> {
                if (Ui.confirmer("Supprimer « " + depense.libelle() + " » ?")) {
                    try {
                        controller.supprimer(depense.id());
                        charger();
                        ToastNotification.show(tableau,"Dépense supprimée.");
                    } catch (Exception exception) {
                        Ui.erreur(exception);
                    }
                }
            },
            () -> true,
            () -> UserSession.getInstance().isAdmin()
        );

        Button ajouter=new Button("+ Ajouter dépense");Ui.button(ajouter,"btn-primary");
        Button modifier=new Button("Modifier");Ui.button(modifier,"btn-secondary");
        Button supprimer=new Button("Supprimer");Ui.button(supprimer,"btn-danger-ghost");
        boolean admin=UserSession.getInstance().isAdmin();
        supprimer.setVisible(admin);supprimer.setManaged(admin);
        Button actualiser=new Button("Actualiser");Ui.button(actualiser,"btn-secondary");
        ajouter.setOnAction(e->formulaire(null));
        modifier.setOnAction(e->{var d=tableau.getSelectionModel().getSelectedItem();
            if(d==null)Ui.info("Sélectionnez une dépense.");else formulaire(d);});
        supprimer.setOnAction(e->{var d=tableau.getSelectionModel().getSelectedItem();
            if(d==null){Ui.info("Sélectionnez une dépense.");return;}
            if(!Ui.confirmer("Supprimer « "+d.libelle()+" » ?"))return;
            try{controller.supprimer(d.id());charger();ToastNotification.show(tableau,"Dépense supprimée.");}catch(Exception ex){Ui.erreur(ex);}});
        actualiser.setOnAction(e->charger());
        HBox commandes=new HBox(8,ajouter,modifier,supprimer,actualiser);
        commandes.getStyleClass().add("stock-actions");
        VBox panneau=new VBox(14,Ui.labelChamp("Liste des dépenses"),recherche,tableau,commandes);
        panneau.getStyleClass().add("panel");
        VBox section=new VBox(14,panneau,etatBudget);
        chantiers.setOnAction(e->charger());
        getChildren().addAll(titres,choix,indicateurs,section);
        try {
            chantiers.setItems(FXCollections.observableArrayList(controller.chantiers()));
            if(!chantiers.getItems().isEmpty()) chantiers.getSelectionModel().select(0);
        }catch(Exception ex){Ui.erreur(ex);}
        charger();
    }
    private VBox carte(String texte,Label valeur) {
        Label label=new Label(texte);label.getStyleClass().add("summary-label");
        valeur.getStyleClass().add("summary-value");
        VBox card=new VBox(9,label,valeur);card.getStyleClass().add("summary-card");
        card.setMaxWidth(Double.MAX_VALUE);return card;
    }
    private TableColumn<Depense,String> col(String titre,Function<Depense,String> fn){
        TableColumn<Depense,String> c=new TableColumn<>(titre);
        c.setCellValueFactory(r->new SimpleStringProperty(fn.apply(r.getValue())));return c;
    }
    private void charger() {
        Choix ch=chantiers.getValue();if(ch==null)return;
        try {
            depenses.setAll(controller.lister(ch.id()));
            Budget b=controller.budget(ch.id());
            prevu.setText(b.prevu()+" DH");
            consomme.setText(b.depenses()+" DH");
            restant.setText(b.restant()+" DH");
            etatBudget.setText(b.depasse()?"Budget dépassé pour ce chantier":"Budget respecté");
            etatBudget.getStyleClass().setAll("status-pill",b.depasse()?"status-danger":"status-active");
        }catch(Exception ex){Ui.erreur(ex);}
    }
    private void formulaire(Depense d) {
        Choix ch=chantiers.getValue();if(ch==null){Ui.info("Choisissez un chantier.");return;}
        try {
            var categories=controller.categories();
            if(categories.isEmpty()){Ui.info("Aucune catégorie dans la base.");return;}
            Dialog<ButtonType> dialog=new Dialog<>();
            dialog.setTitle(d==null?"Ajouter une dépense":"Modifier une dépense");
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK,ButtonType.CANCEL);
            ComboBox<Choix> categorie=new ComboBox<>(FXCollections.observableArrayList(categories));
            categorie.setValue(categories.stream().filter(c->d!=null&&c.id()==d.idCategorie()).findFirst().orElse(categories.get(0)));
            TextField libelle=new TextField(d==null?"":d.libelle());
            TextField montant=new TextField(d==null?"":d.montant().toPlainString());
            DatePicker date=new DatePicker(d==null?LocalDate.now():d.date());
            Ui.input(categorie);Ui.input(libelle);Ui.input(montant);Ui.input(date);
            GridPane grille=new GridPane();grille.setHgap(12);grille.setVgap(12);grille.setPadding(new Insets(16));
            grille.addRow(0,Ui.labelChamp("Chantier"),new Label(ch.libelle()));
            grille.addRow(1,Ui.labelChamp("Catégorie"),categorie);
            grille.addRow(2,Ui.labelChamp("Libellé"),libelle);
            grille.addRow(3,Ui.labelChamp("Montant (DH)"),montant);
            grille.addRow(4,Ui.labelChamp("Date"),date);
            dialog.getDialogPane().setContent(grille);
            dialog.getDialogPane().getStylesheets().add(
                java.util.Objects.requireNonNull(getClass().getResource("/css/style.css")).toExternalForm());
            dialog.getDialogPane().getStyleClass().add("panel");
            ((Button)dialog.getDialogPane().lookupButton(ButtonType.OK)).getStyleClass().add("btn-primary");
            if(dialog.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;
            Utilisateur connecte=SessionManager.getUtilisateur();
            if(connecte==null)throw new IllegalStateException("Veuillez vous connecter à l'application.");
            Depense valeur=controller.creer(d==null?0:d.id(),ch.id(),categorie.getValue().id(),
                d==null?connecte.getIdUser():d.idUser(),libelle.getText(),montant.getText(),date.getValue());
            if(d==null)controller.ajouter(valeur);else controller.modifier(valeur);
            charger();
            ToastNotification.show(tableau,d==null?"Dépense ajoutée avec succès.":"Dépense modifiée avec succès.");
        }catch(Exception ex){Ui.erreur(ex);}
    }
}
