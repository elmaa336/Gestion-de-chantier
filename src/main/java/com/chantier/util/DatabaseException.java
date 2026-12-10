package com.chantier.util;

public class DatabaseException extends Exception {
    private static final long serialVersionUID = 1L;

    public DatabaseException(String userFriendlyMessage) {
        super(userFriendlyMessage);
    }

    public DatabaseException(String userFriendlyMessage, Throwable cause) {
        super(userFriendlyMessage, cause);
    }
}
