package com.example.moddownloader.model;

import java.util.ArrayList;
import java.util.List;

public final class AppSettings {
    private String downloadFolder;
    private String shaderFolder;
    private String resourcePackFolder;
    private String curseForgeApiKey = "";
    private String minecraftVersion = "";
    private Loader loader = Loader.ANY;
    private ModSource source = ModSource.BOTH;
    private ContentType contentType = ContentType.MODS;
    private CategoryOption category = CategoryOption.ALL;
    private List<FavoriteEntry> favorites = new ArrayList<>();
    private List<HistoryEntry> history = new ArrayList<>();

    public String getDownloadFolder() {
        return downloadFolder;
    }

    public void setDownloadFolder(String downloadFolder) {
        this.downloadFolder = downloadFolder;
    }

    public String getShaderFolder() {
        return shaderFolder;
    }

    public void setShaderFolder(String shaderFolder) {
        this.shaderFolder = shaderFolder;
    }

    public String getResourcePackFolder() {
        return resourcePackFolder;
    }

    public void setResourcePackFolder(String resourcePackFolder) {
        this.resourcePackFolder = resourcePackFolder;
    }

    public String getCurseForgeApiKey() {
        return curseForgeApiKey == null ? "" : curseForgeApiKey;
    }

    public void setCurseForgeApiKey(String curseForgeApiKey) {
        this.curseForgeApiKey = curseForgeApiKey;
    }

    public String getMinecraftVersion() {
        return minecraftVersion == null ? "" : minecraftVersion;
    }

    public void setMinecraftVersion(String minecraftVersion) {
        this.minecraftVersion = minecraftVersion;
    }

    public Loader getLoader() {
        return loader == null ? Loader.ANY : loader;
    }

    public void setLoader(Loader loader) {
        this.loader = loader;
    }

    public ModSource getSource() {
        return source == null ? ModSource.BOTH : source;
    }

    public void setSource(ModSource source) {
        this.source = source;
    }

    public ContentType getContentType() {
        return contentType == null ? ContentType.MODS : contentType;
    }

    public void setContentType(ContentType contentType) {
        this.contentType = contentType;
    }

    public CategoryOption getCategory() {
        return category == null ? CategoryOption.ALL : category;
    }

    public void setCategory(CategoryOption category) {
        this.category = category;
    }

    public List<FavoriteEntry> getFavorites() {
        return favorites;
    }

    public void setFavorites(List<FavoriteEntry> favorites) {
        this.favorites = favorites == null ? new ArrayList<>() : favorites;
    }

    public List<HistoryEntry> getHistory() {
        return history;
    }

    public void setHistory(List<HistoryEntry> history) {
        this.history = history == null ? new ArrayList<>() : history;
    }
}
