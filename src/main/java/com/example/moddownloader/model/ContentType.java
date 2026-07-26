package com.example.moddownloader.model;

public enum ContentType {
    MODS("Mods", "mod", 6, "mods"),
    SHADERS("Shaders", "shader", 6552, "shaderpacks"),
    RESOURCE_PACKS("Resource Packs", "resourcepack", 12, "resourcepacks");

    private final String displayName;
    private final String modrinthType;
    private final int curseForgeClassId;
    private final String minecraftFolder;

    ContentType(String displayName, String modrinthType, int curseForgeClassId, String minecraftFolder) {
        this.displayName = displayName;
        this.modrinthType = modrinthType;
        this.curseForgeClassId = curseForgeClassId;
        this.minecraftFolder = minecraftFolder;
    }

    public String modrinthType() {
        return modrinthType;
    }

    public int curseForgeClassId() {
        return curseForgeClassId;
    }

    public String minecraftFolder() {
        return minecraftFolder;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
