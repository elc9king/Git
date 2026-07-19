package com.example.moddownloader.service;

import com.example.moddownloader.model.DownloadCandidate;
import com.example.moddownloader.model.DownloadStatus;
import com.example.moddownloader.model.DownloadTaskInfo;
import javafx.application.Platform;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class DownloadService implements AutoCloseable {
    private final ExecutorService executor = Executors.newFixedThreadPool(Math.max(2, Runtime.getRuntime().availableProcessors() / 2));
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public CompletableFuture<Path> download(DownloadCandidate candidate, Path folder, DownloadTaskInfo info) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                update(info, DownloadStatus.RUNNING, 0, "Downloading");
                Files.createDirectories(folder);
                Path target = uniqueTarget(folder, candidate.fileName());
                HttpRequest request = HttpRequest.newBuilder(URI.create(candidate.downloadUrl()))
                        .timeout(Duration.ofMinutes(5))
                        .header("User-Agent", "MinecraftModDownloader/1.0")
                        .GET()
                        .build();
                HttpResponse<InputStream> response = http.send(request, HttpResponse.BodyHandlers.ofInputStream());
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    throw new IllegalStateException("Download failed with HTTP " + response.statusCode());
                }
                long total = response.headers().firstValueAsLong("Content-Length").orElse(-1);
                try (InputStream input = response.body(); OutputStream output = Files.newOutputStream(target)) {
                    byte[] buffer = new byte[8192];
                    long readTotal = 0;
                    int read;
                    while ((read = input.read(buffer)) != -1) {
                        output.write(buffer, 0, read);
                        readTotal += read;
                        if (total > 0) {
                            update(info, DownloadStatus.RUNNING, Math.min(1, (double) readTotal / total), "Downloading");
                        }
                    }
                }
                update(info, DownloadStatus.COMPLETE, 1, "Complete");
                return target;
            } catch (Exception e) {
                update(info, DownloadStatus.FAILED, 0, e.getMessage());
                throw new RuntimeException(e);
            }
        }, executor);
    }

    private Path uniqueTarget(Path folder, String fileName) {
        Path target = folder.resolve(fileName);
        if (!Files.exists(target)) {
            return target;
        }
        String base = fileName;
        String extension = "";
        int dot = fileName.lastIndexOf('.');
        if (dot > 0) {
            base = fileName.substring(0, dot);
            extension = fileName.substring(dot);
        }
        int index = 2;
        while (Files.exists(folder.resolve(base + "-" + index + extension))) {
            index++;
        }
        return folder.resolve(base + "-" + index + extension);
    }

    private void update(DownloadTaskInfo info, DownloadStatus status, double progress, String message) {
        Platform.runLater(() -> {
            info.statusProperty().set(status);
            info.progressProperty().set(progress);
            info.messageProperty().set(message);
        });
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}
