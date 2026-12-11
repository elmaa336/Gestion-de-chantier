package com.chantier.util;

import java.sql.SQLException;

public final class SqlExceptionHandler {
    private SqlExceptionHandler() {
    }

    @FunctionalInterface
    public interface SqlSupplier<T> {
        T get() throws SQLException, DatabaseException;
    }

    @FunctionalInterface
    public interface SqlAction {
        void run() throws SQLException, DatabaseException;
    }

    public static <T> T call(SqlSupplier<T> operation) throws DatabaseException {
        try {
            return operation.get();
        } catch (SQLException exception) {
            throw handle(exception);
        }
    }

    public static void run(SqlAction operation) throws DatabaseException {
        try {
            operation.run();
        } catch (SQLException exception) {
            throw handle(exception);
        }
    }

    public static DatabaseException handle(SQLException exception) {
        int errorCode = exception.getErrorCode();
        String sqlState = exception.getSQLState() == null ? "" : exception.getSQLState();

        System.err.println("[SQL ERROR] Code: " + errorCode
                + " | SQLState: " + sqlState
                + " | Message: " + exception.getMessage());

        if (sqlState.startsWith("08")) {
            return new DatabaseException(
                    "Impossible de se connecter à la base de données. Vérifiez que le serveur MySQL (XAMPP) est démarré.",
                    exception);
        }

        if (exception instanceof java.sql.SQLTimeoutException) {
            return new DatabaseException(
                    "La base de données met trop de temps à répondre. Veuillez réessayer.",
                    exception);
        }

        return switch (errorCode) {
            case 1062 -> new DatabaseException(
                    "Cet enregistrement existe déjà (email ou identifiant en double).",
                    exception);
            case 1451 -> new DatabaseException(
                    "Suppression impossible : cet élément est encore utilisé dans d'autres données.",
                    exception);
            case 1452 -> new DatabaseException(
                    "Opération impossible : l'élément associé n'existe pas.",
                    exception);
            case 1045 -> new DatabaseException(
                    "Accès refusé à la base de données : vérifiez l'identifiant et le mot de passe MySQL.",
                    exception);
            case 1049 -> new DatabaseException(
                    "Base de données 'gestion_de_chantier' introuvable sur le serveur.",
                    exception);
            default -> new DatabaseException(
                    "Une erreur de base de données est survenue. Veuillez réessayer.",
                    exception);
        };
    }
}
