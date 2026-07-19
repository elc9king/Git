package com.example.moddownloader.service;

import com.example.moddownloader.api.ApiException;
import com.example.moddownloader.api.CurseForgeClient;
import com.example.moddownloader.api.ModApiClient;
import com.example.moddownloader.api.ModrinthClient;
import com.example.moddownloader.model.ModResult;
import com.example.moddownloader.model.ModSource;
import com.example.moddownloader.model.SearchCriteria;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

public final class SearchService implements AutoCloseable {
    private final ExecutorService executor = Executors.newFixedThreadPool(4);
    private final ModApiClient modrinth = new ModrinthClient();
    private final ModApiClient curseForge;

    public SearchService(Supplier<String> curseForgeKeySupplier) {
        curseForge = new CurseForgeClient(curseForgeKeySupplier);
    }

    public CompletableFuture<List<ModResult>> search(SearchCriteria criteria) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return switch (criteria.source()) {
                    case MODRINTH -> modrinth.search(criteria);
                    case CURSEFORGE -> curseForge.search(criteria);
                    case BOTH -> searchBoth(criteria);
                };
            } catch (ApiException e) {
                throw new RuntimeException(e);
            }
        }, executor);
    }

    public ModApiClient clientFor(ModSource source) {
        return source == ModSource.CURSEFORGE ? curseForge : modrinth;
    }

    private List<ModResult> searchBoth(SearchCriteria criteria) throws ApiException {
        List<ModResult> results = new ArrayList<>();
        ApiException failure = null;
        try {
            results.addAll(modrinth.search(criteria));
        } catch (ApiException e) {
            failure = e;
        }
        try {
            results.addAll(curseForge.search(criteria));
        } catch (ApiException e) {
            if (failure != null) {
                throw new ApiException(failure.getMessage() + "\n" + e.getMessage(), e);
            }
        }
        results.sort(Comparator.comparingLong(ModResult::downloads).reversed());
        if (results.isEmpty() && failure != null) {
            throw failure;
        }
        return results;
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}
