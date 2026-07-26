package com.example.moddownloader.service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;

public final class MinecraftLocator {
    private MinecraftLocator() {
    }

    public static Optional<Path> detectModsFolder() {
        return detectFolder("mods");
    }

    public static Optional<Path> detectShaderFolder() {
        return detectFolder("shaderpacks");
    }

    public static Optional<Path> detectResourcePackFolder() {
        return detectFolder("resourcepacks");
    }

    private static Optional<Path> detectFolder(String child) {
        Path minecraft = detectMinecraftFolder();
        Path mods = minecraft.resolve(child);
        try {
            Files.createDirectories(mods);
        } catch (Exception ignored) {
            return Optional.empty();
        }
        return Optional.of(mods);
    }

    private static Path detectMinecraftFolder() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String home = System.getProperty("user.home");
        if (os.contains("win")) {
            String appData = System.getenv("APPDATA");
            if (appData != null && !appData.isBlank()) {
                return Path.of(appData, ".minecraft");
            }
        }
        if (os.contains("mac")) {
            return Path.of(home, "Library", "Application Support", "minecraft");
        }
        return Path.of(home, ".minecraft");
    }
}
