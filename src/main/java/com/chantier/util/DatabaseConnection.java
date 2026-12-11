package com.chantier.util;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.SQLTimeoutException;
import java.util.Properties;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Gère la configuration et un pool léger, thread-safe, de connexions MySQL.
 *
 * <p>Chaque appel à {@link #getConnection()} retourne une connexion enveloppée dont
 * {@link Connection#close()} réinitialise l'état transactionnel et remet la connexion
 * physique dans le pool au lieu de fermer le socket TCP.</p>
 */
public final class DatabaseConnection {

    private static final int MAX_POOL_SIZE = 10;
    private static final long BORROW_TIMEOUT_SECONDS = 10;
    private static final int VALIDATION_TIMEOUT_SECONDS = 2;
    private static final String DEFAULT_CONNECT_TIMEOUT_MS = "5000";
    private static final String DEFAULT_SOCKET_TIMEOUT_MS = "15000";

    private static DatabaseConnection instance;

    private final String url;
    private final Properties connectionProperties;
    private final Semaphore permits = new Semaphore(MAX_POOL_SIZE, true);
    private final ConcurrentLinkedDeque<Connection> idleConnections = new ConcurrentLinkedDeque<>();
    private volatile boolean shuttingDown;

    private DatabaseConnection() {
        Properties properties = new Properties();

        try (InputStream input =
                     DatabaseConnection.class.getResourceAsStream("/db.properties")) {

            if (input == null) {
                throw new IllegalStateException(
                        "db.properties introuvable. " +
                        "Copiez db.properties.example vers db.properties."
                );
            }

            properties.load(input);

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Erreur lors du chargement de db.properties.",
                    e
            );
        }

        url = properties.getProperty("db.url");
        String user = properties.getProperty("db.user");
        String password = properties.getProperty("db.password");

        if (url == null || url.isBlank()
                || user == null
                || password == null) {

            throw new IllegalStateException(
                    "Configuration MySQL incomplète dans db.properties."
            );
        }

        connectionProperties = new Properties();
        connectionProperties.setProperty("user", user);
        connectionProperties.setProperty("password", password);
        if (!url.contains("connectTimeout=")) {
            connectionProperties.setProperty("connectTimeout", DEFAULT_CONNECT_TIMEOUT_MS);
        }
        if (!url.contains("socketTimeout=")) {
            connectionProperties.setProperty("socketTimeout", DEFAULT_SOCKET_TIMEOUT_MS);
        }
        if (!url.contains("tcpKeepAlive=")) {
            connectionProperties.setProperty("tcpKeepAlive", "true");
        }
    }

    /**
     * Retourne l'instance unique du gestionnaire.
     */
    public static synchronized DatabaseConnection getInstance() {
        if (instance == null) {
            instance = new DatabaseConnection();
        }
        return instance;
    }

    /**
     * Emprunte une connexion MySQL valide depuis le pool (ou en ouvre une nouvelle).
     */
    public Connection getConnection() throws SQLException {
        if (shuttingDown) {
            throw new SQLException("Le pool de connexions est en cours d'arrêt.", "08003");
        }

        boolean acquired;
        try {
            acquired = permits.tryAcquire(BORROW_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new SQLException("Interruption lors de l'attente d'une connexion MySQL.", "08001", interrupted);
        }

        if (!acquired) {
            throw new SQLTimeoutException(
                    "Délai d'attente dépassé : toutes les connexions MySQL sont occupées.", "08001");
        }

        try {
            Connection physical = borrowOrCreatePhysical();
            return wrapPooledConnection(physical);
        } catch (SQLException | RuntimeException failure) {
            permits.release();
            throw failure;
        }
    }

    /** Retourne une connexion du pool pour Stock, Matériel et Dépenses. */
    public Connection openNewConnection() throws SQLException {
        return getConnection();
    }

    /** Nombre de connexions actuellement disponibles dans le pool. */
    public int getIdleConnectionCount() {
        return idleConnections.size();
    }

    /** Nombre de connexions actuellement empruntées par l'application. */
    public int getActiveConnectionCount() {
        return MAX_POOL_SIZE - permits.availablePermits();
    }

    /** Ferme proprement toutes les connexions inactives (appelé à la fermeture de l'application). */
    public static synchronized void shutdown() {
        if (instance != null) {
            instance.closeIdleConnections(true);
        }
    }

    /** Vide les connexions inactives sans bloquer les réouvertures ultérieures. */
    public void evictIdleConnections() {
        closeIdleConnections(false);
    }

    private void closeIdleConnections(boolean markShuttingDown) {
        if (markShuttingDown) {
            shuttingDown = true;
        }
        Connection conn;
        while ((conn = idleConnections.pollFirst()) != null) {
            closeQuietly(conn);
        }
    }

    private Connection borrowOrCreatePhysical() throws SQLException {
        Connection candidate;
        while ((candidate = idleConnections.pollFirst()) != null) {
            if (isHealthy(candidate)) {
                return candidate;
            }
            closeQuietly(candidate);
        }
        return DriverManager.getConnection(url, connectionProperties);
    }

    private boolean isHealthy(Connection connection) {
        try {
            return !connection.isClosed() && connection.isValid(VALIDATION_TIMEOUT_SECONDS);
        } catch (SQLException ignored) {
            return false;
        }
    }

    private void releasePhysical(Connection physical) {
        try {
            if (shuttingDown || physical == null) {
                closeQuietly(physical);
                return;
            }
            if (!physical.isClosed()) {
                if (!physical.getAutoCommit()) {
                    physical.rollback();
                    physical.setAutoCommit(true);
                }
                physical.clearWarnings();
                idleConnections.offerFirst(physical);
            }
        } catch (SQLException ignored) {
            closeQuietly(physical);
        } finally {
            permits.release();
        }
    }

    private Connection wrapPooledConnection(Connection physical) {
        AtomicBoolean closed = new AtomicBoolean(false);
        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> invokePooled(proxy, physical, closed, method, args)
        );
    }

    private Object invokePooled(Object proxy, Connection physical, AtomicBoolean closed,
                                Method method, Object[] args) throws Throwable {
        String name = method.getName();
        if ("close".equals(name) && method.getParameterCount() == 0) {
            if (closed.compareAndSet(false, true)) {
                releasePhysical(physical);
            }
            return null;
        }
        if ("isClosed".equals(name) && method.getParameterCount() == 0) {
            return closed.get() || physical.isClosed();
        }
        if ("equals".equals(name) && method.getParameterCount() == 1) {
            return proxy == args[0];
        }
        if ("hashCode".equals(name) && method.getParameterCount() == 0) {
            return System.identityHashCode(proxy);
        }
        if ("toString".equals(name) && method.getParameterCount() == 0) {
            return "PooledConnection[closed=" + closed.get() + ", delegate=" + physical + "]";
        }
        if (closed.get()) {
            throw new SQLException("La connexion a déjà été fermée.", "08003");
        }
        try {
            return method.invoke(physical, args);
        } catch (InvocationTargetException invocationError) {
            throw invocationError.getTargetException();
        }
    }

    private static void closeQuietly(Connection connection) {
        if (connection == null) {
            return;
        }
        try {
            connection.close();
        } catch (SQLException ignored) {
            // Fermeture best-effort.
        }
    }
}
