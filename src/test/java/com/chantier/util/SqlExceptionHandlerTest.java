package com.chantier.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.sql.SQLException;
import org.junit.jupiter.api.Test;

class SqlExceptionHandlerTest {
    @Test
    void mapsKnownMySqlErrorCodesToFriendlyMessages() {
        assertMessage(1062, null, "Cet enregistrement existe déjà (email ou identifiant en double).");
        assertMessage(1451, null,
                "Suppression impossible : cet élément est encore utilisé dans d'autres données.");
        assertMessage(1452, null, "Opération impossible : l'élément associé n'existe pas.");
        assertMessage(1045, null,
                "Accès refusé à la base de données : vérifiez l'identifiant et le mot de passe MySQL.");
        assertMessage(1049, null, "Base de données 'gestion_de_chantier' introuvable sur le serveur.");
    }

    @Test
    void mapsConnectionSqlStatesToFriendlyMessage() {
        String message =
                "Impossible de se connecter à la base de données. Vérifiez que le serveur MySQL (XAMPP) est démarré.";

        for (String sqlState : new String[]{"08S01", "08001", "08003", "08004", "08007"}) {
            SQLException cause = new SQLException("connection failure", sqlState, 1);
            DatabaseException exception = SqlExceptionHandler.handle(cause);

            assertEquals(message, exception.getMessage());
            assertSame(cause, exception.getCause());
        }
    }

    @Test
    void mapsSqlExceptionWithoutVendorCodeOrConnectionStateToGenericMessage() {
        assertMessage(0, null,
                "Une erreur de base de données est survenue. Veuillez réessayer.");
    }

    @Test
    void mapsUnknownErrorsToGenericMessageAndPreservesCause() {
        SQLException cause = new SQLException("unexpected", "HY000", 9999);

        DatabaseException exception = SqlExceptionHandler.handle(cause);

        assertEquals("Une erreur de base de données est survenue. Veuillez réessayer.",
                exception.getMessage());
        assertSame(cause, exception.getCause());
    }

    private static void assertMessage(int errorCode, String sqlState, String expectedMessage) {
        DatabaseException exception =
                SqlExceptionHandler.handle(new SQLException("test", sqlState, errorCode));

        assertEquals(expectedMessage, exception.getMessage());
    }
}
