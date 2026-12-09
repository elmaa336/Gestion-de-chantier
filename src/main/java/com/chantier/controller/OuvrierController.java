
package com.chantier.controller;

import com.chantier.dao.OuvrierDAO;
import com.chantier.dao.QualificationDAO;
import com.chantier.dao.AffectationDAO;
import com.chantier.model.Ouvrier;
import com.chantier.model.Qualification;
import com.chantier.util.DatabaseConnection;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.TableRow;

import java.sql.Connection;
import java.sql.SQLException;

public class OuvrierController {

    @FXML private TextField nomField;
    @FXML private TextField prenomField;
    @FXML private TextField cinField;
    @FXML private TextField telephoneField;
    @FXML private TextField salaireField;

    @FXML private TextField rechercheField;
    @FXML private TextField filterChantierField;
    @FXML private TextField filterTauxPresenceField;

    @FXML private ComboBox<Qualification> qualificationCombo;
    @FXML private CheckBox actifCheck;

    @FXML private ComboBox<Qualification> filtreQualificationCombo;
    @FXML private CheckBox disponiblesCheck;

    @FXML private TableView<Ouvrier> ouvrierTable;

    @FXML private TableColumn<Ouvrier, Integer> idColumn;
    @FXML private TableColumn<Ouvrier, String> nomColumn;
    @FXML private TableColumn<Ouvrier, String> prenomColumn;
    @FXML private TableColumn<Ouvrier, String> cinColumn;
    @FXML private TableColumn<Ouvrier, String> telephoneColumn;
    @FXML private TableColumn<Ouvrier, Double> salaireColumn;
    @FXML private TableColumn<Ouvrier, String> qualificationColumn;
    @FXML private TableColumn<Ouvrier, Boolean> actifColumn;

    private final OuvrierDAO ouvrierDAO = new OuvrierDAO();
    private final QualificationDAO qualificationDAO =
            new QualificationDAO();
    private final AffectationDAO affectationDAO =
            new AffectationDAO();

    private final ObservableList<Ouvrier> listeOuvriers =
            FXCollections.observableArrayList();

    private final ObservableList<Qualification> listeQualifications =
            FXCollections.observableArrayList();

    // Connexion à la base de données
    private Connection getConnection() throws SQLException {
        return DatabaseConnection
                .getInstance()
                .getConnection();
    }

    // Initialisation
    @FXML
    public void initialize() {

        idColumn.setCellValueFactory(
                new PropertyValueFactory<>("idOuvrier"));

        nomColumn.setCellValueFactory(
                new PropertyValueFactory<>("nom"));

        prenomColumn.setCellValueFactory(
                new PropertyValueFactory<>("prenom"));

        cinColumn.setCellValueFactory(
                new PropertyValueFactory<>("cin"));

        telephoneColumn.setCellValueFactory(
                new PropertyValueFactory<>("telephone"));

        salaireColumn.setCellValueFactory(
                new PropertyValueFactory<>("salaireJour"));

        actifColumn.setCellValueFactory(
                new PropertyValueFactory<>("actif"));

        qualificationColumn.setCellValueFactory(cell ->
                new javafx.beans.property.SimpleStringProperty(
                        String.valueOf(
                                cell.getValue().getIdQualification()
                        )
                )
        );

        ouvrierTable.setItems(listeOuvriers);

        chargerQualifications();

        filtreQualificationCombo.setItems(
                FXCollections.observableArrayList(listeQualifications)
        );

        installerMenuContextuel();

        afficherOuvriers();

        // Recherche automatique par texte
        rechercheField.textProperty().addListener(
                (observable, ancienneValeur, nouvelleValeur) ->
                        appliquerRechercheMulticritere()
        );
    }

    // Charger les qualifications
    private void chargerQualifications() {

        listeQualifications.clear();

        try (Connection connection = getConnection()) {

            listeQualifications.addAll(
                    qualificationDAO.afficherToutes(connection)
            );

            qualificationCombo.setItems(listeQualifications);

        } catch (SQLException e) {
            afficherErreur(
                    "Erreur de chargement des qualifications", e);
        }
    }

    // Afficher tous les ouvriers
    @FXML
    public void afficherOuvriers() {

        listeOuvriers.clear();

        try (Connection connection = getConnection()) {

            listeOuvriers.addAll(
                    ouvrierDAO.afficherTous(connection)
            );

        } catch (SQLException e) {
            afficherErreur("Erreur de chargement des ouvriers", e);
        }
    }

    // Recherche multicritère avancée
    private void appliquerRechercheMulticritere() {

        if (filtreQualificationCombo == null
                || disponiblesCheck == null
                || rechercheField == null) {
            return;
        }

        String recherche = rechercheField.getText();

        Qualification qualification =
                filtreQualificationCombo.getValue();

        int idQualification = (qualification == null)
                ? 0
                : qualification.getIdQualification();

        boolean disponiblesSeulement =
                disponiblesCheck.isSelected();

        int idChantier = 0;
        double tauxPresenceMinimum = -1;

        // Filtre chantier
        String chantierTexte = filterChantierField.getText().trim();

        if (!chantierTexte.isEmpty()) {
            try {
                idChantier = Integer.parseInt(chantierTexte);

                if (idChantier <= 0) {
                    afficherMessage(
                            "L'identifiant du chantier doit être positif.");
                    return;
                }

            } catch (NumberFormatException e) {
                afficherMessage(
                        "Saisissez un identifiant de chantier valide.");
                return;
            }
        }

        // Filtre taux de présence
        String tauxTexte =
                filterTauxPresenceField.getText().trim();

        if (!tauxTexte.isEmpty()) {
            try {
                tauxPresenceMinimum = Double.parseDouble(
                        tauxTexte.replace(",", ".")
                );

                if (tauxPresenceMinimum < 0
                        || tauxPresenceMinimum > 100) {
                    afficherMessage(
                            "Le taux doit être compris entre 0 et 100.");
                    return;
                }

            } catch (NumberFormatException e) {
                afficherMessage(
                        "Saisissez un taux de présence valide.");
                return;
            }
        }

        listeOuvriers.clear();

        try (Connection connection = getConnection()) {

            listeOuvriers.addAll(
                    ouvrierDAO.rechercherAvecFiltres(
                            connection,
                            recherche,
                            idQualification,
                            disponiblesSeulement,
                            idChantier,
                            tauxPresenceMinimum
                    )
            );

        } catch (SQLException e) {
            afficherErreur(
                    "Erreur lors de la recherche multicritère", e);
        }
    }

    // Ajouter un ouvrier
    @FXML
    public void ajouterOuvrier() {

        if (!champsValides()) {
            return;
        }

        Qualification qualification =
                qualificationCombo.getValue();

        Ouvrier ouvrier = new Ouvrier(
                0,
                nomField.getText().trim(),
                prenomField.getText().trim(),
                cinField.getText().trim(),
                telephoneField.getText().trim(),
                Double.parseDouble(
                        salaireField.getText().trim().replace(",", ".")
                ),
                qualification.getIdQualification(),
                actifCheck.isSelected()
        );

        try (Connection connection = getConnection()) {

            if (ouvrierDAO.ajouter(connection, ouvrier)) {
                afficherMessage("Ouvrier ajouté avec succès.");
                viderChamps();
                afficherOuvriers();
            }

        } catch (SQLException e) {
            afficherErreur("Erreur lors de l'ajout", e);
        }
    }

    // Modifier un ouvrier
    @FXML
    public void modifierOuvrier() {

        Ouvrier selection =
                ouvrierTable.getSelectionModel().getSelectedItem();

        if (selection == null) {
            afficherMessage("Sélectionnez un ouvrier.");
            return;
        }

        if (!champsValides()) {
            return;
        }

        Qualification qualification =
                qualificationCombo.getValue();

        selection.setNom(nomField.getText().trim());
        selection.setPrenom(prenomField.getText().trim());
        selection.setCin(cinField.getText().trim());
        selection.setTelephone(telephoneField.getText().trim());

        selection.setSalaireJour(
                Double.parseDouble(
                        salaireField.getText().trim().replace(",", ".")
                )
        );

        selection.setIdQualification(
                qualification.getIdQualification());

        selection.setActif(actifCheck.isSelected());

        try (Connection connection = getConnection()) {

            if (ouvrierDAO.modifier(connection, selection)) {
                afficherMessage("Ouvrier modifié avec succès.");
                viderChamps();
                afficherOuvriers();
            }

        } catch (SQLException e) {
            afficherErreur("Erreur lors de la modification", e);
        }
    }

    // Supprimer un ouvrier
    @FXML
    public void supprimerOuvrier() {

        Ouvrier selection =
                ouvrierTable.getSelectionModel().getSelectedItem();

        if (selection == null) {
            afficherMessage("Sélectionnez un ouvrier.");
            return;
        }

        Alert confirmation =
                new Alert(Alert.AlertType.CONFIRMATION);

        confirmation.setTitle("Confirmation");
        confirmation.setHeaderText("Supprimer cet ouvrier ?");
        confirmation.setContentText(selection.getNom());

        if (confirmation.showAndWait().orElse(ButtonType.CANCEL)
                == ButtonType.OK) {

            try (Connection connection = getConnection()) {

                if (ouvrierDAO.supprimer(
                        connection, selection.getIdOuvrier())) {

                    afficherMessage("Ouvrier supprimé.");
                    viderChamps();
                    afficherOuvriers();
                }

            } catch (SQLException e) {
                afficherErreur(
                        "Erreur lors de la suppression", e);
            }
        }
    }

    // Sélectionner un ouvrier
    @FXML
    public void selectionnerOuvrier() {

        Ouvrier selection =
                ouvrierTable.getSelectionModel().getSelectedItem();

        if (selection == null) {
            return;
        }

        nomField.setText(selection.getNom());
        prenomField.setText(selection.getPrenom());
        cinField.setText(selection.getCin());
        telephoneField.setText(selection.getTelephone());

        salaireField.setText(
                String.valueOf(selection.getSalaireJour()));

        actifCheck.setSelected(selection.isActif());

        for (Qualification q : listeQualifications) {

            if (q.getIdQualification()
                    == selection.getIdQualification()) {

                qualificationCombo.setValue(q);
                break;
            }
        }
    }

    // Vider les champs
    @FXML
    public void viderChamps() {

        nomField.clear();
        prenomField.clear();
        cinField.clear();
        telephoneField.clear();
        salaireField.clear();

        qualificationCombo.getSelectionModel().clearSelection();
        actifCheck.setSelected(true);

        ouvrierTable.getSelectionModel().clearSelection();
    }

    // Vérifier les champs
    private boolean champsValides() {

        if (nomField.getText().isBlank()
                || prenomField.getText().isBlank()
                || cinField.getText().isBlank()
                || telephoneField.getText().isBlank()
                || salaireField.getText().isBlank()
                || qualificationCombo.getValue() == null) {

            afficherMessage("Remplissez tous les champs.");
            return false;
        }

        try {

            double salaire = Double.parseDouble(
                    salaireField.getText().trim().replace(",", "."));

            if (salaire < 0) {
                afficherMessage(
                        "Le salaire doit être positif.");
                return false;
            }

        } catch (NumberFormatException e) {
            afficherMessage(
                    "Le salaire doit être un nombre valide.");
            return false;
        }

        return true;
    }

    // Appliquer les filtres
    @FXML
    public void appliquerFiltres() {
        appliquerRechercheMulticritere();
    }

    // Réinitialiser les filtres
    @FXML
    public void reinitialiserFiltres() {

        filtreQualificationCombo.getSelectionModel()
                .clearSelection();

        disponiblesCheck.setSelected(false);
        rechercheField.clear();
        filterChantierField.clear();
        filterTauxPresenceField.clear();

        appliquerRechercheMulticritere();
    }

    // Installer le menu contextuel sur les lignes du tableau
    private void installerMenuContextuel() {

        ouvrierTable.setRowFactory(table -> {

            TableRow<Ouvrier> row = new TableRow<>();

            MenuItem affecterItem =
                    new MenuItem("Affectation rapide");

            affecterItem.setOnAction(event -> {

                Ouvrier ouvrier = row.getItem();

                if (ouvrier != null) {
                    affectationRapide(ouvrier);
                }
            });

            ContextMenu menu = new ContextMenu(affecterItem);

            row.setContextMenu(menu);

            row.setOnContextMenuRequested(event -> {

                if (!row.isEmpty()) {
                    ouvrierTable.getSelectionModel()
                            .select(row.getItem());
                }
            });

            return row;
        });
    }

    // Affectation rapide d'un ouvrier à un chantier
    private void affectationRapide(Ouvrier ouvrier) {

        TextInputDialog dialog = new TextInputDialog();

        dialog.setTitle("Affectation rapide");
        dialog.setHeaderText(
                "Affecter " + ouvrier.getNom()
                        + " " + ouvrier.getPrenom()
        );
        dialog.setContentText(
                "Saisissez l'identifiant du chantier :"
        );

        dialog.showAndWait().ifPresent(texte -> {

            try {

                int idChantier = Integer.parseInt(texte.trim());

                if (idChantier <= 0) {
                    afficherMessage(
                            "L'identifiant doit être positif.");
                    return;
                }

                try (Connection connection = getConnection()) {

                    boolean resultat =
                            affectationDAO.affecterOuvrier(
                                    connection,
                                    ouvrier.getIdOuvrier(),
                                    idChantier
                            );

                    if (resultat) {
                        afficherMessage(
                                "Ouvrier affecté au chantier avec succès.");
                    } else {
                        afficherMessage(
                                "Cet ouvrier possède déjà une affectation active.");
                    }

                    appliquerRechercheMulticritere();
                }

            } catch (NumberFormatException e) {

                afficherMessage(
                        "Identifiant du chantier invalide.");

            } catch (SQLException e) {

                afficherErreur(
                        "Erreur lors de l'affectation", e);
            }
        });
    }

    // Message d'information
    private void afficherMessage(String message) {

        Alert alert =
                new Alert(Alert.AlertType.INFORMATION);

        alert.setContentText(message);
        alert.showAndWait();
    }

    // Message d'erreur
    private void afficherErreur(String message, Exception e) {

        Alert alert =
                new Alert(Alert.AlertType.ERROR);

        alert.setTitle("Erreur");
        alert.setHeaderText(message);
        alert.setContentText(e.getMessage());

        alert.showAndWait();
    }
}
