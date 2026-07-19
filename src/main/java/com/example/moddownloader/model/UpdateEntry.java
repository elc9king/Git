package com.example.moddownloader.model;

public record UpdateEntry(
        String title,
        String source,
        String installedFile,
        String latestVersion,
        String message
) {
}
