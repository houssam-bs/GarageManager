package com.garagemanager.util;

import javafx.concurrent.Task;
import javafx.application.Platform;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.RejectedExecutionException;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/** Execute les acces base hors du thread JavaFX avec un pool borne reutilisable. */
public final class Async {
    private static final Logger LOGGER = Logger.getLogger(Async.class.getName());
    private static final AtomicInteger THREAD_NUMBER = new AtomicInteger();
    private static final ThreadFactory FACTORY = work -> {
        Thread thread = new Thread(work, "garage-db-" + THREAD_NUMBER.incrementAndGet());
        thread.setDaemon(true);
        return thread;
    };
    // Limite a la fois la concurrence JDBC et le nombre de taches en attente.
    private static final ExecutorService EXECUTOR = new ThreadPoolExecutor(
            4, 4, 0L, TimeUnit.MILLISECONDS,
            new ArrayBlockingQueue<>(64), FACTORY,
            new ThreadPoolExecutor.AbortPolicy());

    private Async() {}

    public static <T> void run(Callable<T> work, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        Objects.requireNonNull(work, "work");
        Objects.requireNonNull(onSuccess, "onSuccess");
        Objects.requireNonNull(onError, "onError");
        Task<T> task = new Task<>() {
            @Override protected T call() throws Exception { return work.call(); }
        };
        task.setOnSucceeded(e -> onSuccess.accept(task.getValue()));
        task.setOnFailed(e -> onError.accept(task.getException()));
        try {
            EXECUTOR.execute(task);
        } catch (RejectedExecutionException ex) {
            LOGGER.log(Level.SEVERE, "Impossible de planifier une operation asynchrone.", ex);
            Platform.runLater(() -> onError.accept(ex));
        }
    }
}
