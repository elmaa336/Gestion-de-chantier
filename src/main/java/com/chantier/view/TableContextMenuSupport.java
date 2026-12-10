package com.chantier.view;

import javafx.scene.control.ContextMenu;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.scene.control.TextField;

import java.net.URL;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;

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
        install(table, viewDetails, edit, delete, canEdit, canDelete, null, null);
    }

    public static <T> void install(
            TableView<T> table,
            Consumer<T> viewDetails,
            Consumer<T> edit,
            Consumer<T> delete,
            BooleanSupplier canEdit,
            BooleanSupplier canDelete,
            String additionalActionLabel,
            Consumer<T> additionalAction
    ) {
        Objects.requireNonNull(table, "table");
        Objects.requireNonNull(viewDetails, "viewDetails");
        Objects.requireNonNull(edit, "edit");
        Objects.requireNonNull(delete, "delete");
        Objects.requireNonNull(canEdit, "canEdit");
        Objects.requireNonNull(canDelete, "canDelete");
        if ((additionalActionLabel == null) != (additionalAction == null)) {
            throw new IllegalArgumentException("The additional action label and callback must be provided together.");
        }

        if (table.getPlaceholder() == null) {
            Label empty = new Label("Aucune donnée disponible pour le moment.");
            empty.getStyleClass().add("table-empty-state");
            table.setPlaceholder(empty);
        }

        table.setRowFactory(ignored -> {
            TableRow<T> row = new TableRow<>();
            MenuItem detailsItem = new MenuItem("Voir détails");
            MenuItem editItem = new MenuItem("Modifier");
            MenuItem deleteItem = new MenuItem("Supprimer");
            ContextMenu menu = new ContextMenu(detailsItem, editItem, deleteItem);
            MenuItem additionalItem = null;
            if (additionalAction != null) {
                additionalItem = new MenuItem(additionalActionLabel);
                menu.getItems().add(additionalItem);
            }
            menu.getStyleClass().add("table-context-menu");
            MenuItem extraItem = additionalItem;
            Runnable updateMenuState = () -> {
                boolean available = !row.isEmpty() && row.getItem() != null;
                detailsItem.setDisable(!available);
                editItem.setDisable(!available || !canEdit.getAsBoolean());
                deleteItem.setDisable(!available || !canDelete.getAsBoolean());
                if (extraItem != null) {
                    extraItem.setDisable(!available);
                }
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
            if (additionalAction != null) {
                additionalItem.setOnAction(event ->
                        applyToSelection(table, additionalAction));
            }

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
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty() && row.getItem() != null) {
                    table.getSelectionModel().select(row.getItem());
                    viewDetails.accept(row.getItem());
                }
            });

            return row;
        });

        table.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            T selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) return;
            if (event.getCode() == KeyCode.DELETE && canDelete.getAsBoolean()) {
                delete.accept(selected);
                event.consume();
            } else if (event.getCode() == KeyCode.ENTER) {
                if (canEdit.getAsBoolean()) edit.accept(selected);
                else viewDetails.accept(selected);
                event.consume();
            }
        });
    }

    /** Connects live case-insensitive text filtering while preserving column sorting. */
    public static <T> void installSearch(TableView<T> table, TextField search,
                                         ObservableList<T> source, Function<T, String> searchableText) {
        FilteredList<T> filtered = new FilteredList<>(source, item -> true);
        SortedList<T> sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);
        search.textProperty().addListener((observable, oldValue, newValue) -> {
            String query = newValue == null ? "" : newValue.trim().toLowerCase(java.util.Locale.ROOT);
            filtered.setPredicate(item -> query.isEmpty() || String.valueOf(searchableText.apply(item))
                    .toLowerCase(java.util.Locale.ROOT).contains(query));
        });
    }

    private static <T> void applyToSelection(TableView<T> table, Consumer<T> action) {
        T selected = table.getSelectionModel().getSelectedItem();
        if (selected != null) {
            action.accept(selected);
        }
    }
}
