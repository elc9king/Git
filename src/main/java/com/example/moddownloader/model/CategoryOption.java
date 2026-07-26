package com.example.moddownloader.model;

public enum CategoryOption {
    ALL("All", ""),
    OPTIMIZATION("Optimization", "optimization"),
    CURSED("Cursed", "cursed"),
    UTILITY("Utility", "utility"),
    TECHNOLOGY("Technology", "technology"),
    MAGIC("Magic", "magic"),
    ADVENTURE("Adventure", "adventure"),
    WORLD_GEN("World Gen", "worldgen"),
    STORAGE("Storage", "storage"),
    COSMETIC("Cosmetic", "cosmetic");

    private final String displayName;
    private final String modrinthCategory;

    CategoryOption(String displayName, String modrinthCategory) {
        this.displayName = displayName;
        this.modrinthCategory = modrinthCategory;
    }

    public String modrinthCategory() {
        return modrinthCategory;
    }

    public boolean isFiltered() {
        return this != ALL;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
