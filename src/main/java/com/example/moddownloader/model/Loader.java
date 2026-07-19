package com.example.moddownloader.model;

public enum Loader {
    ANY("Any", ""),
    FABRIC("Fabric", "fabric"),
    FORGE("Forge", "forge"),
    NEOFORGE("NeoForge", "neoforge"),
    QUILT("Quilt", "quilt");

    private final String displayName;
    private final String apiName;

    Loader(String displayName, String apiName) {
        this.displayName = displayName;
        this.apiName = apiName;
    }

    public String apiName() {
        return apiName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
