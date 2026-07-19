package com.example.moddownloader.model;

public enum ModSource {
    MODRINTH("Modrinth"),
    CURSEFORGE("CurseForge"),
    BOTH("Both");

    private final String displayName;

    ModSource(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
