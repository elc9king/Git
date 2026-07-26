package com.example.moddownloader.service;

import com.example.moddownloader.model.AppSettings;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class SettingsService {
    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .enable(SerializationFeature.INDENT_OUTPUT)
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    private final Path settingsFile;

    public SettingsService() {
        settingsFile = Path.of(System.getProperty("user.home"), ".minecraft-mod-downloader", "settings.json");
    }

    public AppSettings load() {
        try {
            if (Files.exists(settingsFile)) {
                return mapper.readValue(settingsFile.toFile(), AppSettings.class);
            }
        } catch (IOException ignored) {
            // A corrupt settings file should not prevent the app from starting.
        }
        AppSettings settings = new AppSettings();
        MinecraftLocator.detectModsFolder().ifPresent(path -> settings.setDownloadFolder(path.toString()));
        MinecraftLocator.detectShaderFolder().ifPresent(path -> settings.setShaderFolder(path.toString()));
        MinecraftLocator.detectResourcePackFolder().ifPresent(path -> settings.setResourcePackFolder(path.toString()));
        return settings;
    }

    public void save(AppSettings settings) throws IOException {
        Files.createDirectories(settingsFile.getParent());
        mapper.writeValue(settingsFile.toFile(), settings);
    }

    public Path settingsFile() {
        return settingsFile;
    }
}
