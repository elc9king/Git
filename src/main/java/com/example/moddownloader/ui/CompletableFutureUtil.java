package com.example.moddownloader.ui;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class CompletableFutureUtil {
    private static final ExecutorService EXECUTOR = Executors.newCachedThreadPool();

    private CompletableFutureUtil() {
    }

    static <T> CompletableFuture<T> runAsync(ThrowingSupplier<T> supplier) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return supplier.get();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }, EXECUTOR);
    }

    @FunctionalInterface
    interface ThrowingSupplier<T> {
        T get() throws Exception;
    }
}
