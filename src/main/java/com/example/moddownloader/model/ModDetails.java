package com.example.moddownloader.model;

import java.util.List;

public record ModDetails(
        ModResult mod,
        String longDescription,
        String sourceUrl,
        String issuesUrl,
        String wikiUrl,
        List<String> categories,
        List<String> gameVersions,
        List<String> loaders
) {
}
