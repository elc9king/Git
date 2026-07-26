package com.example.moddownloader.service;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ExecutorServiceProvider {

    private static final ExecutorService EXECUTOR =
            Executors.newCachedThreadPool();

    private ExecutorServiceProvider() {
    }

    public static ExecutorService getExecutor() {
        return EXECUTOR;
    }
}