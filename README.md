# Minecraft Mod Downloader

A Java 21 JavaFX desktop app for searching and downloading Minecraft mods from Modrinth and CurseForge.

## Features

- Modern dark JavaFX interface
- Modrinth and CurseForge search
- Source toggle: Modrinth, CurseForge, or Both
- Minecraft version and loader filters
- Download folder chooser with `.minecraft/mods` auto-detection
- Favorites, download history, and JSON settings
- Multi-threaded downloads with progress
- Installed mod update checker

## Requirements

- Java 21
- Maven 3.9+
- A CurseForge Core API key for CurseForge search and downloads

## Run

```bash
mvn javafx:run
```

## Package

```bash
mvn clean package
```

The runnable JAR is created in `target/minecraft-mod-downloader-1.0.0.jar`.

## Notes

CurseForge requires an API key. Add it in the Settings panel before using CurseForge search.
