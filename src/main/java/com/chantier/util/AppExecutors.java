package com.chantier.util;

import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Pool d'exécution partagé pour les tâches de fond (accès MySQL, statistiques, notifications).
 * Évite la création non bornée de threads et garantit un arrêt propre à la fermeture de l'application.
 */
public final class AppExecutors {

    private static final int POOL_SIZE =
            Math.max(2, Math.min(6, Runtime.getRuntime().availableProcessors()));
    private static final AtomicInteger THREAD_COUNTER = new AtomicInteger(1);

    private static volatile ExecutorService executor = createExecutor();

    private AppExecutors() {
    }

    private static ExecutorService createExecutor() {
        ThreadFactory factory = runnable -> {
            Thread thread = new Thread(runnable, "chantier-worker-" + THREAD_COUNTER.getAndIncrement());
            thread.setDaemon(true);
            thread.setUncaughtExceptionHandler((t, e) ->
                    System.err.println("[WORKER ERROR] Thread " + t.getName() + " : " + e));
            return thread;
        };
        return Executors.newFixedThreadPool(POOL_SIZE, factory);
    }

    private static synchronized ExecutorService ensureExecutor() {
        if (executor == null || executor.isShutdown() || executor.isTerminated()) {
            executor = createExecutor();
        }
        return executor;
    }

    /** Soumet une tâche (ex. {@link javafx.concurrent.Task}) sur le pool de fond. */
    public static Future<?> submit(Runnable task) {
        Objects.requireNonNull(task, "task");
        return ensureExecutor().submit(task);
    }

    /** Arrête proprement le pool lors de la fermeture de l'application. */
    public static synchronized void shutdown() {
        ExecutorService current = executor;
        if (current == null || current.isShutdown()) {
            return;
        }
        current.shutdownNow();
        try {
            current.awaitTermination(2, TimeUnit.SECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}
