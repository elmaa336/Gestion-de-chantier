package com.chantier.stock.view;

import com.chantier.stock.controller.MaterielController;
import com.chantier.stock.model.Materiel;
import com.chantier.util.UserSession;
import com.chantier.view.TableContextMenuSupport;
import com.chantier.view.ToastNotification;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import com.chantier.stock.service.FiltresStock;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.List;
import java.util.function.Function;

public class MaterielView extends VBox {
    private final MaterielController controller=new MaterielController();
    private final TableView<Materiel> tableau=new TableView<>();
    private final javafx.collections.ObservableList<Materiel> materiels=FXCollections.observableArrayList();
    private final TextField recherche=new TextField();
    private final ComboBox<String> filtreDisponibilite=new ComboBox<>();
    private final FilteredList<Materiel> visibles=new FilteredList<>(materiels);
    private final Label resultats=new Label("0 résultats");
    private final Label total=new Label("—");
    private final Label disponible=new Label("—");
    private final Label affecte=new Label("—");

    public MaterielView() {
        getStyleClass().addAll("stock-page","dashboard-page");
        VBox titres=new VBox(5,Ui.titre("Gestion du matériel"),
            Ui.sousTitre("Équipements réutilisables, disponibilité et affectations"));
        HBox indicateurs=new HBox(12,carte("Matériels",total),carte("Disponibles",disponible),carte("Indisponibles",affecte));
        indicateurs.getStyleClass().add("summary-row");
        indicateurs.getChildren().forEach(n->HBox.setHgrow(n,Priority.ALWAYS));

        TableColumn<Materiel,String> etat=col("Disponible",m->m.disponible()?"Oui":"Non");
        etat.setCellFactory(c->new TableCell<>() {
            final Label badge=new Label();
            @Override protected void updateItem(String value,boolean empty){
                super.updateItem(value,empty);
                if(empty||value==null){setGraphic(null);return;}
                badge.setText(value);
                badge.getStyleClass().setAll("status-pill",value.equals("Oui")?"status-active":"status-inactive");
                setGraphic(badge);setText(null);
            }
        });
        tableau.getColumns().addAll(List.of(col("ID",m->""+m.id()),col("Nom",Materiel::nom),
            col("Référence",Materiel::reference),col("État",Materiel::etat),etat));
        tableau.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tableau.getStyleClass().add("data-table");
        tableau.setMinHeight(390);
        recherche.setPromptText("Rechercher un matériel…");Ui.input(recherche);
        SortedList<Materiel> tries=new SortedList<>(visibles);
        tries.comparatorProperty().bind(tableau.comparatorProperty());
        tableau.setItems(tries);
        filtreDisponibilite.getItems().addAll("Tous les matériels","Disponibles","Indisponibles");
        filtreDisponibilite.setValue("Tous les matériels"); Ui.input(filtreDisponibilite);
        recherche.textProperty().addListener((o,a,v)->appliquerFiltres());
        filtreDisponibilite.valueProperty().addListener((o,a,v)->appliquerFiltres());
        Button reset=new Button("Effacer les filtres"); Ui.button(reset,"btn-secondary");
        reset.setOnAction(e->{recherche.clear();filtreDisponibilite.setValue("Tous les matériels");});
        FlowPane filtres=new FlowPane(8,8,filtreDisponibilite,reset,resultats);
        TableContextMenuSupport.install(
            tableau,
            materiel -> Ui.info("Matériel : " + materiel.nom()
                + "\nRéférence : " + materiel.reference()
                + "\nÉtat : " + materiel.etat()
                + "\nDisponible : " + (materiel.disponible() ? "Oui" : "Non")),
            this::formulaire,
            materiel -> {
                if (Ui.confirmer("Supprimer « " + materiel.nom() + " » ?")) {
                    try {
                        controller.supprimer(materiel.id());
                        charger();
                        ToastNotification.show(tableau,"Matériel supprimé.");
                    } catch (Exception exception) {
                        Ui.erreur(exception);
                    }
                }
            },
            () -> true,
            () -> UserSession.getInstance().isAdmin()
        );

        Button ajouter=new Button("+ Ajouter");Ui.button(ajouter,"btn-primary");
        Button modifier=new Button("Modifier");Ui.button(modifier,"btn-secondary");
        Button supprimer=new Button("Supprimer");Ui.button(supprimer,"btn-danger-ghost");
        boolean admin=UserSession.getInstance().isAdmin();
        supprimer.setVisible(admin);supprimer.setManaged(admin);
        Button attribuer=new Button("Affecter à un chantier");Ui.button(attribuer,"btn-secondary");
        Button liberer=new Button("Libérer");Ui.button(liberer,"btn-secondary");
        Button actualiser=new Button("Actualiser");Ui.button(actualiser,"btn-secondary");
        ajouter.setOnAction(e->formulaire(null));
        modifier.setOnAction(e->{var m=selection();if(m!=null)formulaire(m);});
        supprimer.setOnAction(e->{var m=selection();if(m!=null&&Ui.confirmer("Supprimer « "+m.nom()+" » ?")){
            try{controller.supprimer(m.id());charger();ToastNotification.show(tableau,"Matériel supprimé.");}catch(Exception ex){Ui.erreur(ex);}}});
        attribuer.setOnAction(e->{var m=selection();if(m!=null){try{
            Integer id=Ui.demanderEntier("Affectation","ID du chantier destinataire :");
            if(id!=null){controller.affecter(m.id(),id);charger();Ui.info("Matériel affecté.");}
        }catch(Exception ex){Ui.erreur(ex);}}});
        liberer.setOnAction(e->{var m=selection();if(m!=null){try{
            controller.liberer(m.id());charger();Ui.info("Matériel libéré.");
        }catch(Exception ex){Ui.erreur(ex);}}});
        actualiser.setOnAction(e->charger());
        FlowPane boutons=new FlowPane(8,8,ajouter,modifier,supprimer,attribuer,liberer,actualiser,ExportRapport.bouton(tableau,"materiel"));
        boutons.getStyleClass().add("stock-actions");
        VBox tableauPanel=new VBox(15,Ui.labelChamp("Inventaire des équipements"),recherche,filtres,tableau,boutons);
        tableauPanel.getStyleClass().add("panel");
        getChildren().addAll(titres,indicateurs,tableauPanel);
        charger();
    }
    private void appliquerFiltres() {
        visibles.setPredicate(FiltresStock.materiels(recherche.getText(),filtreDisponibilite.getValue()));
        resultats.setText(visibles.size()+" résultat(s)");
    }
    private VBox carte(String label,Label valeur) {
        Label l=new Label(label);l.getStyleClass().add("summary-label");
        valeur.getStyleClass().add("summary-value");
        VBox card=new VBox(9,l,valeur);card.getStyleClass().add("summary-card");
        card.setMaxWidth(Double.MAX_VALUE);return card;
    }
    private TableColumn<Materiel,String> col(String titre,Function<Materiel,String> fn) {
        TableColumn<Materiel,String> c=new TableColumn<>(titre);
        c.setCellValueFactory(r->new SimpleStringProperty(fn.apply(r.getValue())));return c;
    }
    private Materiel selection() {
        Materiel m=tableau.getSelectionModel().getSelectedItem();
        if(m==null)Ui.info("Sélectionnez un matériel.");return m;
    }
    private void charger() {
        try {
            List<Materiel> data=controller.lister();
            materiels.setAll(data);
            appliquerFiltres();
            total.setText(String.valueOf(data.size()));
            disponible.setText(String.valueOf(data.stream().filter(Materiel::disponible).count()));
            affecte.setText(String.valueOf(data.stream().filter(m->!m.disponible()).count()));
        }catch(Exception e){Ui.erreur(e);}
    }
    private void formulaire(Materiel materiel) {
        String[] v=Ui.formulaire(materiel==null?"Ajouter matériel":"Modifier matériel",
            new String[]{"Nom","Référence","État"},
            materiel==null?new String[]{"","","Bon état"}:new String[]{materiel.nom(),materiel.reference(),materiel.etat()});
        if(v==null)return;
        try {
            if(materiel==null)controller.ajouter(v[0],v[1],v[2]);
            else controller.modifier(materiel.id(),v[0],v[1],v[2]);
            charger();
            ToastNotification.show(tableau,materiel==null?"Matériel ajouté avec succès.":"Matériel modifié avec succès.");
        }catch(Exception e){Ui.erreur(e);}
    }
}
