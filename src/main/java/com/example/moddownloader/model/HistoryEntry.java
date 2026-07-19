package com.example.moddownloader.model;

import java.time.Instant;

public record HistoryEntry(
        String modId,
        String title,
        String source,
        String versionName,
        String fileName,
        String folder,
        Instant downloadedAt
) {
}
