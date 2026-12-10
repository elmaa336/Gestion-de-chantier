package com.chantier.stock.view;

import com.chantier.stock.controller.StockController;
import com.chantier.stock.service.FiltresStock;
import com.chantier.stock.service.StatistiquesStock;
import javafx.scene.chart.*;
import com.chantier.util.SessionManager;
import com.chantier.util.UserSession;
import com.chantier.model.Utilisateur;
import com.chantier.stock.model.*;
import com.chantier.view.TableContextMenuSupport;
import com.chantier.view.ToastNotification;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.List;
import java.util.function.Function;

/** Page de stock intégrée avec le CSS du groupe (style.css). */
public class StockView extends VBox {
    private final StockController controller=new StockController();
    private final TableView<Materiau> tableau=new TableView<>();
    private final javafx.collections.ObservableList<Materiau> materiaux=FXCollections.observableArrayList();
    private final TextField recherche=new TextField();
    private final ComboBox<String> filtreUnite=new ComboBox<>();
    private final ComboBox<String> filtreEtat=new ComboBox<>();
    private final FilteredList<Materiau> visibles=new FilteredList<>(materiaux);
    private final Label nbResultats=new Label("0 résultat");
    private final ComboBox<Materiau> materiauMouvement=new ComboBox<>();
    private final ComboBox<String> type=new ComboBox<>();
    private final TextField quantite=new TextField("1");
    private final ComboBox<Choix> chantier=new ComboBox<>();
    private final TextField fournisseur=new TextField();
    private final Label utilisateur=new Label();
    private final TextArea historique=new TextArea();
    private final Label nbMateriaux=new Label("—");
    private final Label nbFaibles=new Label("—");
    private final Label nbDisponibles=new Label("—");

    private final PieChart repartition=new PieChart();
    private final BarChart<String,Number> valeurs=new BarChart<>(new CategoryAxis(),new NumberAxis());
    private final Label valeurTotale=new Label("0 DH");

    public StockView() {
        getStyleClass().addAll("stock-page","dashboard-page");
        setFillWidth(true);
        VBox titres=new VBox(5,Ui.titre("Gestion du stock"),Ui.sousTitre("Matériaux, mouvements et alertes de seuil minimum"));
        titres.getStyleClass().add("stock-heading");

        HBox indicateurs=new HBox(12,
            carte("Matériaux référencés",nbMateriaux),
            carte("Stock normal",nbDisponibles),
            carte("Sous le seuil",nbFaibles)
        );
        indicateurs.getStyleClass().add("summary-row");
        indicateurs.getChildren().forEach(n->HBox.setHgrow(n,Priority.ALWAYS));

        TableColumn<Materiau,String> etat=colonne("État",m->m.sousSeuil()?"Stock faible":"Normal");
        etat.setCellFactory(c->new TableCell<>() {
            final Label badge=new Label();
            @Override protected void updateItem(String value,boolean empty) {
                super.updateItem(value,empty);
                if(empty||value==null) {setGraphic(null);return;}
                badge.setText(value);
                badge.getStyleClass().setAll("status-pill",value.equals("Normal")?"status-active":"status-warning");
                setGraphic(badge); setText(null);
            }
        });
        tableau.getColumns().addAll(List.of(colonne("ID",m->""+m.id()),
            colonne("Matériau",Materiau::nom),colonne("Unité",Materiau::unite),
            colonne("Stock",m->m.quantiteStock().toPlainString()),
            colonne("Seuil",m->m.seuilMinimum().toPlainString()),
            colonne("Prix",m->m.prixUnitaire().toPlainString()),etat));
        tableau.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tableau.getStyleClass().add("data-table");
        tableau.setPlaceholder(Ui.sousTitre("Aucun matériau — cliquez sur « Ajouter »."));
        tableau.setMinHeight(350);
        tableau.setPrefHeight(440);
        recherche.setPromptText("Rechercher un matériau…");
        Ui.input(recherche);
        SortedList<Materiau> tries=new SortedList<>(visibles);
        tries.comparatorProperty().bind(tableau.comparatorProperty());
        tableau.setItems(tries);
        filtreEtat.getItems().addAll("Tous les stocks", "Stock faible", "Stock normal");
        filtreEtat.setValue("Tous les stocks");
        filtreUnite.setValue("Toutes les unités");
        filtreEtat.setPromptText("État du stock");
        filtreUnite.setPromptText("Unité");
        Ui.input(filtreEtat); Ui.input(filtreUnite);
        filtreEtat.setPrefWidth(175); filtreUnite.setPrefWidth(175);
        recherche.textProperty().addListener((obs,ancienne,valeur)->appliquerFiltres());
        filtreEtat.valueProperty().addListener((obs,ancienne,valeur)->appliquerFiltres());
        filtreUnite.valueProperty().addListener((obs,ancienne,valeur)->appliquerFiltres());
        Button reinitialiser=new Button("Effacer les filtres");
        Ui.button(reinitialiser,"btn-secondary");
        reinitialiser.setOnAction(e->{
            recherche.clear(); filtreEtat.setValue("Tous les stocks");
            filtreUnite.setValue("Toutes les unités");
            appliquerFiltres();
        });
        FlowPane filtres=new FlowPane(8,8,filtreUnite,filtreEtat,reinitialiser,nbResultats);
        filtres.setAlignment(Pos.CENTER_LEFT);
        tableau.getSelectionModel().selectedItemProperty().addListener((obs,old,now)->{
            if(now!=null) {materiauMouvement.setValue(now);chargerHistorique(now.id());}
        });
        TableContextMenuSupport.install(
            tableau,
            materiau -> Ui.info("Matériau : " + materiau.nom()
                + "\nUnité : " + materiau.unite()
                + "\nStock : " + materiau.quantiteStock()
                + "\nSeuil minimum : " + materiau.seuilMinimum()
                + "\nPrix unitaire : " + materiau.prixUnitaire() + " DH"),
            this::formulaireMateriau,
            materiau -> {
                if (Ui.confirmer("Supprimer « " + materiau.nom()
                        + " » ? La suppression est impossible si des mouvements le référencent.")) {
                    try {
                        controller.supprimer(materiau.id());
                        charger();
                        ToastNotification.show(tableau,"Matériau supprimé.");
                    } catch (Exception exception) {
                        Ui.erreur(exception);
                    }
                }
            },
            () -> true,
            () -> UserSession.getInstance().isAdmin()
        );

        Button ajouter=new Button("+ Ajouter"); Ui.button(ajouter,"btn-primary");
        Button modifier=new Button("Modifier"); Ui.button(modifier,"btn-secondary");
        Button supprimer=new Button("Supprimer"); Ui.button(supprimer,"btn-danger-ghost");
        boolean admin=UserSession.getInstance().isAdmin();
        supprimer.setVisible(admin);supprimer.setManaged(admin);
        Button actualiser=new Button("Actualiser"); Ui.button(actualiser,"btn-secondary");
        ajouter.setOnAction(e->formulaireMateriau(null));
        modifier.setOnAction(e->{var m=tableau.getSelectionModel().getSelectedItem();
            if(m!=null) formulaireMateriau(m);else Ui.info("Choisissez un matériau.");});
        supprimer.setOnAction(e->supprimerMateriau()); actualiser.setOnAction(e->charger());
        FlowPane actions=new FlowPane(8,8,ajouter,modifier,supprimer,actualiser,ExportRapport.bouton(tableau,"stock"));
        actions.getStyleClass().add("stock-actions");
        VBox liste=new VBox(12, titreSection("Liste des matériaux"),recherche,filtres,tableau,actions);
        liste.getStyleClass().add("panel");
        liste.setMinWidth(560); VBox.setVgrow(tableau,Priority.ALWAYS);
        HBox.setHgrow(liste,Priority.ALWAYS);

        type.getItems().addAll("ENTREE","SORTIE");type.setValue("SORTIE");
        for(Control field:new Control[]{materiauMouvement,type,quantite,chantier,fournisseur}) Ui.input(field);
        materiauMouvement.setMaxWidth(Double.MAX_VALUE);
        type.setMaxWidth(Double.MAX_VALUE);
        quantite.setPromptText("Quantité positive");
        chantier.setPromptText("Chantier pour une sortie");
        chantier.setMaxWidth(Double.MAX_VALUE);
        try {
            chantier.setItems(FXCollections.observableArrayList(controller.chantiers()));
        } catch (Exception ex) { Ui.erreur(ex); }
        Utilisateur connecte = SessionManager.getUtilisateur();
        utilisateur.setText(connecte == null ? "Non connecté" : connecte.getNom());
        fournisseur.setPromptText("ID facultatif");
        Button enregistrer=new Button("Enregistrer mouvement");
        Ui.button(enregistrer,"btn-primary"); enregistrer.setMaxWidth(Double.MAX_VALUE);
        enregistrer.setOnAction(e->mouvement());
        historique.setEditable(false);historique.setPrefRowCount(6);
        historique.getStyleClass().add("stock-history");
        VBox details=new VBox(9,titreSection("Entrée / sortie"),
            Ui.labelChamp("Matériau"),materiauMouvement,
            Ui.labelChamp("Type de mouvement"),type,
            Ui.labelChamp("Quantité"),quantite,
            Ui.labelChamp("Chantier (obligatoire pour sortie)"),chantier,
            Ui.labelChamp("Fournisseur (facultatif)"),fournisseur,
            Ui.labelChamp("Utilisateur connecté"),utilisateur,
            enregistrer,titreSection("Historique du matériau"),historique);
        details.getStyleClass().addAll("panel","stock-form");
        details.setPrefWidth(330);details.setMinWidth(260);
        HBox contenu=new HBox(16,liste,details);
        contenu.setAlignment(Pos.TOP_LEFT);
        getChildren().addAll(titres,indicateurs,contenu, panneauStatistiques());
        charger();
    }

    private VBox carte(String label,Label valeur) {
        Label libelle=new Label(label);libelle.getStyleClass().add("summary-label");
        valeur.getStyleClass().add("summary-value");
        VBox card=new VBox(9,libelle,valeur);
        card.getStyleClass().add("summary-card");
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }
    private Label titreSection(String titre) {
        Label l=new Label(titre);l.getStyleClass().add("section-title");return l;
    }
    private TableColumn<Materiau,String> colonne(String titre,Function<Materiau,String> value) {
        TableColumn<Materiau,String> c=new TableColumn<>(titre);
        c.setCellValueFactory(r->new SimpleStringProperty(value.apply(r.getValue())));
        return c;
    }
    private void charger() {
        try {
            List<Materiau> data=controller.lister();
            materiaux.setAll(data);
            String uniteSelectionnee=filtreUnite.getValue();
            List<String> unites=new java.util.ArrayList<>();
            unites.add("Toutes les unités");
            unites.addAll(data.stream().map(Materiau::unite).distinct().sorted().toList());
            filtreUnite.setItems(FXCollections.observableArrayList(unites));
            filtreUnite.setValue(unites.contains(uniteSelectionnee)?uniteSelectionnee:"Toutes les unités");
            appliquerFiltres();
            materiauMouvement.setItems(FXCollections.observableArrayList(data));
            if(!data.isEmpty())materiauMouvement.setValue(data.get(0));
            nbMateriaux.setText(String.valueOf(data.size()));
            nbFaibles.setText(String.valueOf(data.stream().filter(Materiau::sousSeuil).count()));
            nbDisponibles.setText(String.valueOf(data.stream().filter(m->!m.sousSeuil()).count()));
            actualiserStatistiques(data);
        } catch(Exception e) {Ui.erreur(e);}
    }
    private VBox panneauStatistiques() {
        repartition.setTitle("État du stock");
        repartition.setAnimated(false);
        repartition.setPrefHeight(300);
        valeurs.setTitle("Valeur par matériau (DH)");
        valeurs.setAnimated(false);
        valeurs.setLegendVisible(false);
        valeurs.setPrefHeight(300);
        valeurs.getXAxis().setLabel("Matériau");
        valeurs.getYAxis().setLabel("DH");
        HBox graphiques=new HBox(12,repartition,valeurs);
        repartition.setMinWidth(0); valeurs.setMinWidth(0);
        repartition.setMaxWidth(Double.MAX_VALUE); valeurs.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(repartition,Priority.ALWAYS); HBox.setHgrow(valeurs,Priority.ALWAYS);
        VBox panneau=new VBox(12,titreSection("Statistiques du stock"),
            Ui.sousTitre("Tous les matériaux, indépendamment des filtres de recherche"),
            carte("Valeur totale du stock",valeurTotale),graphiques);
        panneau.getStyleClass().addAll("panel","stock-stats-root");
        panneau.getStylesheets().add(getClass().getResource("/css/stock-statistiques.css").toExternalForm());
        return panneau;
    }
    private void actualiserStatistiques(List<Materiau> data) {
        long faibles=StatistiquesStock.nombreFaibles(data);
        long normaux=data.size()-faibles;
        repartition.getData().clear();
        if(normaux>0) repartition.getData().add(new PieChart.Data("Stock normal ("+normaux+")",normaux));
        if(faibles>0) repartition.getData().add(new PieChart.Data("Stock faible ("+faibles+")",faibles));
        XYChart.Series<String,Number> serie=new XYChart.Series<>();
        for(Materiau m:data) serie.getData().add(new XYChart.Data<>(m.nom()+" (#"+m.id()+")",StatistiquesStock.valeur(m)));
        valeurs.getData().setAll(java.util.List.of(serie));
        valeurTotale.setText(StatistiquesStock.valeurTotale(data).setScale(2,java.math.RoundingMode.HALF_UP).toPlainString()+" DH");
    }
    private void appliquerFiltres() {
        visibles.setPredicate(FiltresStock.materiaux(recherche.getText(),filtreUnite.getValue(),filtreEtat.getValue()));
        int n=visibles.size();
        nbResultats.setText(n+(n==1?" résultat":" résultats"));
    }
    private void formulaireMateriau(Materiau existing) {
        String[] valeurs=Ui.formulaire(existing==null?"Ajouter un matériau":"Modifier le matériau",
            new String[]{"Nom","Unité","Seuil minimum","Prix unitaire"},
            existing==null?new String[]{"","sac","10","0"}:
                new String[]{existing.nom(),existing.unite(),existing.seuilMinimum().toPlainString(),existing.prixUnitaire().toPlainString()});
        if(valeurs==null)return;
        try {
            if(existing==null)controller.ajouter(valeurs[0],valeurs[1],valeurs[2],valeurs[3]);
            else controller.modifier(existing.id(),valeurs[0],valeurs[1],valeurs[2],valeurs[3]);
            charger();
            ToastNotification.show(tableau, existing==null?"Matériau ajouté avec succès.":"Matériau modifié avec succès.");
        }catch(Exception e) {Ui.erreur(e);}
    }
    private void supprimerMateriau() {
        Materiau m=tableau.getSelectionModel().getSelectedItem();
        if(m==null) {Ui.info("Sélectionnez un matériau.");return;}
        if(!Ui.confirmer("Supprimer « "+m.nom()+" » ? La suppression est impossible si des mouvements le référencent."))return;
        try {controller.supprimer(m.id());charger();ToastNotification.show(tableau,"Matériau supprimé.");}catch(Exception e){Ui.erreur(e);}
    }
    private void mouvement() {
        Materiau m=materiauMouvement.getValue();
        if(m==null) {Ui.info("Choisissez un matériau.");return;}
        try {
            Utilisateur connecte = SessionManager.getUtilisateur();
            if (connecte == null) throw new IllegalStateException("Veuillez vous connecter à l'application.");
            Choix choisi = chantier.getValue();
            Materiau maj=controller.mouvement(m.id(),type.getValue(),quantite.getText(),
                choisi == null ? "" : Integer.toString(choisi.id()),
                fournisseur.getText(),Integer.toString(connecte.getIdUser()));
            charger();chargerHistorique(m.id());
            quantite.setText("1");
            fournisseur.clear();
            if(maj.sousSeuil()) Ui.info("Mouvement enregistré. Stock faible : "+maj.quantiteStock()+" "+maj.unite());
            else Ui.info("Mouvement enregistré. Nouveau stock : "+maj.quantiteStock()+" "+maj.unite());
        }catch(Exception e){Ui.erreur(e);}
    }
    private void chargerHistorique(int id) {
        try {
            StringBuilder sb=new StringBuilder();
            for(MouvementStock m:controller.historique(id))
                sb.append(m.date()).append(" · ").append(m.type()).append(" · ").append(m.quantite()).append("\n");
            historique.setText(sb.toString());
        }catch(Exception e){historique.setText("Historique indisponible : "+e.getMessage());}
    }
}
