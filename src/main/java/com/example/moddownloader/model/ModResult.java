package com.example.moddownloader.model;

public record ModResult(
        String id,
        String slug,
        String title,
        String author,
        String description,
        String iconUrl,
        String projectUrl,
        String sourceUrl,
        long downloads,
        ModSource source
) {
    public String stableKey() {
        return source().name() + ":" + id();
    }
}
