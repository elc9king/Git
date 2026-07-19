package com.example.moddownloader.model;

public record DownloadCandidate(
        ModResult mod,
        String versionName,
        String fileName,
        String downloadUrl
) {
}
