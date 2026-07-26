package com.example.moddownloader.service;

import javafx.scene.image.Image;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ImageCache {

    private static final HttpClient CLIENT =
            HttpClient.newBuilder()
                    .followRedirects(HttpClient.Redirect.ALWAYS)
                    .build();

    private static final Map<String, Image> MEMORY =
            new ConcurrentHashMap<>();

    private static final Path CACHE_DIR =
            Path.of(System.getProperty("user.home"),
                    ".minecraft-mod-downloader",
                    "cache",
                    "icons");

    static {
        try {
            Files.createDirectories(CACHE_DIR);
        } catch (IOException ignored) {
        }
    }

    private ImageCache() {
    }

    public static Image load(String url) {

        if (url == null || url.isBlank()) {
            return null;
        }

        Image image = MEMORY.get(url);

        if (image != null) {
            return image;
        }

        try {

            Path file = CACHE_DIR.resolve(hash(url) + ".png");

            if (Files.exists(file)) {

                image = new Image(
                        Files.newInputStream(file),
                        64,
                        64,
                        true,
                        true
                );

                MEMORY.put(url, image);

                return image;
            }

            HttpRequest request =
                    HttpRequest.newBuilder(URI.create(url))
                            .GET()
                            .build();

            HttpResponse<InputStream> response =
                    CLIENT.send(
                            request,
                            HttpResponse.BodyHandlers.ofInputStream()
                    );

            Files.copy(
                    response.body(),
                    file
            );

            image = new Image(
                    Files.newInputStream(file),
                    64,
                    64,
                    true,
                    true
            );

            MEMORY.put(url, image);

            return image;

        } catch (Exception e) {

            return null;

        }

    }

    public static void clearMemory() {

        MEMORY.clear();

    }

    public static void clearDisk() throws IOException {

        if (!Files.exists(CACHE_DIR)) {
            return;
        }

        try (var stream = Files.list(CACHE_DIR)) {

            stream.forEach(path -> {

                try {

                    Files.deleteIfExists(path);

                } catch (IOException ignored) {
                }

            });

        }

        MEMORY.clear();

    }

    private static String hash(String input) {

        try {

            MessageDigest md =
                    MessageDigest.getInstance("SHA-256");

            byte[] bytes =
                    md.digest(input.getBytes());

            StringBuilder builder =
                    new StringBuilder();

            for (byte b : bytes) {

                builder.append(
                        String.format("%02x", b)
                );

            }

            return builder.toString();

        } catch (Exception e) {

            return Integer.toHexString(
                    input.hashCode()
            );

        }

    }

}