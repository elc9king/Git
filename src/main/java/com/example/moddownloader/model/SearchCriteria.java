package com.example.moddownloader.model;

public record SearchCriteria(
        String query,
        String minecraftVersion,
        Loader loader,
        ModSource source,
        int limit
) {
    public String normalizedQuery() {
        return query == null ? "" : query.trim();
    }

    public boolean hasMinecraftVersion() {
        return minecraftVersion != null && !minecraftVersion.isBlank();
    }

    public boolean hasLoader() {
        return loader != null && loader != Loader.ANY;
    }
}
