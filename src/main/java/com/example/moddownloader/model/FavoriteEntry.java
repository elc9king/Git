package com.example.moddownloader.model;

public record FavoriteEntry(
        String modId,
        String title,
        String source,
        String projectUrl
) {
    public String stableKey() {
        return source + ":" + modId;
    }
}
