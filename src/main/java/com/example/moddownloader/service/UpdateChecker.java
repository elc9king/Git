package com.example.moddownloader.service;

import com.example.moddownloader.api.ApiException;
import com.example.moddownloader.model.FavoriteEntry;
import com.example.moddownloader.model.Loader;
import com.example.moddownloader.model.ModResult;
import com.example.moddownloader.model.ModSource;
import com.example.moddownloader.model.SearchCriteria;
import com.example.moddownloader.model.UpdateEntry;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class UpdateChecker {
    private final SearchService searchService;

    public UpdateChecker(SearchService searchService) {
        this.searchService = searchService;
    }

    public List<UpdateEntry> check(Path folder, List<FavoriteEntry> favorites, String minecraftVersion, Loader loader) {
        List<UpdateEntry> updates = new ArrayList<>();
        if (folder == null || !Files.isDirectory(folder)) {
            updates.add(new UpdateEntry("Mods folder", "Local", "", "", "Choose a valid mods folder first."));
            return updates;
        }

        List<String> installedFiles = listJarFiles(folder);
        if (installedFiles.isEmpty()) {
            updates.add(new UpdateEntry("Installed mods", "Local", "", "", "No .jar files were found in the selected folder."));
        }

        SearchCriteria criteria = new SearchCriteria("", minecraftVersion, loader, ModSource.BOTH,
                com.example.moddownloader.model.ContentType.MODS,
                com.example.moddownloader.model.CategoryOption.ALL, 1);
        for (FavoriteEntry favorite : favorites) {
            ModSource source = ModSource.valueOf(favorite.source());
            ModResult mod = new ModResult(favorite.modId(), "", favorite.title(), "", "", "", favorite.projectUrl(), "", 0, source);
            String matchingFile = installedFiles.stream()
                    .filter(file -> file.toLowerCase().contains(simpleToken(favorite.title())))
                    .findFirst()
                    .orElse("Not found locally");
            try {
                String latest = searchService.clientFor(source).latestVersionLabel(mod, criteria);
                updates.add(new UpdateEntry(favorite.title(), favorite.source(), matchingFile, latest, "Latest version found."));
            } catch (ApiException | IllegalArgumentException e) {
                updates.add(new UpdateEntry(favorite.title(), favorite.source(), matchingFile, "", e.getMessage()));
            }
        }
        return updates;
    }

    private List<String> listJarFiles(Path folder) {
        try (var stream = Files.list(folder)) {
            return stream
                    .filter(path -> path.getFileName().toString().endsWith(".jar"))
                    .map(path -> path.getFileName().toString())
                    .toList();
        } catch (Exception e) {
            return List.of();
        }
    }

    private String simpleToken(String title) {
        String normalized = title.toLowerCase().replaceAll("[^a-z0-9]+", "");
        return normalized.length() > 6 ? normalized.substring(0, 6) : normalized;
    }
}
