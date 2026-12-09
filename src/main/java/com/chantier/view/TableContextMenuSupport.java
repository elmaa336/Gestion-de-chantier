package com.chantier.view;

import javafx.scene.control.ContextMenu;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.Node;

import java.net.URL;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public final class TableContextMenuSupport {
    private TableContextMenuSupport() {
    }

    public static void styleDialog(Dialog<?> dialog) {
        Objects.requireNonNull(dialog, "dialog");
        URL stylesheet = Objects.requireNonNull(
                TableContextMenuSupport.class.getResource("/css/style.css"),
                "Missing shared stylesheet: /css/style.css"
        );
        String stylesheetUrl = stylesheet.toExternalForm();
        if (!dialog.getDialogPane().getStylesheets().contains(stylesheetUrl)) {
            dialog.getDialogPane().getStylesheets().add(stylesheetUrl);
        }
        dialog.getDialogPane().getStyleClass().add("workspace-dialog");
        for (ButtonType type : dialog.getDialogPane().getButtonTypes()) {
            Node button = dialog.getDialogPane().lookupButton(type);
            if (button instanceof Button control) {
                control.getStyleClass().add(type == ButtonType.OK ? "btn-primary" : "btn-secondary");
            }
        }
    }

    public static <T> void install(
            TableView<T> table,
            Consumer<T> viewDetails,
            Consumer<T> edit,
            Consumer<T> delete,
            BooleanSupplier canEdit,
            BooleanSupplier canDelete
    ) {
        Objects.requireNonNull(table, "table");
        Objects.requireNonNull(viewDetails, "viewDetails");
        Objects.requireNonNull(edit, "edit");
        Objects.requireNonNull(delete, "delete");
        Objects.requireNonNull(canEdit, "canEdit");
        Objects.requireNonNull(canDelete, "canDelete");

        table.setRowFactory(ignored -> {
            TableRow<T> row = new TableRow<>();
            MenuItem detailsItem = new MenuItem("Voir détails");
            MenuItem editItem = new MenuItem("Modifier");
            MenuItem deleteItem = new MenuItem("Supprimer");
            ContextMenu menu = new ContextMenu(detailsItem, editItem, deleteItem);
            menu.getStyleClass().add("table-context-menu");
            Runnable updateMenuState = () -> {
                boolean available = !row.isEmpty() && row.getItem() != null;
                detailsItem.setDisable(!available);
                editItem.setDisable(!available || !canEdit.getAsBoolean());
                deleteItem.setDisable(!available || !canDelete.getAsBoolean());
            };

            detailsItem.setOnAction(event -> applyToSelection(table, viewDetails));
            editItem.setOnAction(event -> {
                if (canEdit.getAsBoolean()) {
                    applyToSelection(table, edit);
                }
            });
            deleteItem.setOnAction(event -> {
                if (canDelete.getAsBoolean()) {
                    applyToSelection(table, delete);
                }
            });

            row.emptyProperty().addListener((observable, wasEmpty, isEmpty) ->
                    row.setContextMenu(isEmpty ? null : menu));
            row.setContextMenu(row.isEmpty() ? null : menu);

            menu.setOnShowing(event -> {
                if (!row.isEmpty() && row.getItem() != null) {
                    table.getSelectionModel().select(row.getItem());
                }
                updateMenuState.run();
            });

            row.setOnContextMenuRequested(event -> {
                if (row.isEmpty() || row.getItem() == null) {
                    event.consume();
                    return;
                }
                table.getSelectionModel().select(row.getItem());
                updateMenuState.run();
            });

            return row;
        });
    }

    private static <T> void applyToSelection(TableView<T> table, Consumer<T> action) {
        T selected = table.getSelectionModel().getSelectedItem();
        if (selected != null) {
            action.accept(selected);
        }
    }
}
