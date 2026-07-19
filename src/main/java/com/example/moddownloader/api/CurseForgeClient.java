package com.example.moddownloader.api;

import com.example.moddownloader.model.DownloadCandidate;
import com.example.moddownloader.model.Loader;
import com.example.moddownloader.model.ModResult;
import com.example.moddownloader.model.ModSource;
import com.example.moddownloader.model.SearchCriteria;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class CurseForgeClient implements ModApiClient {
    private static final String BASE_URL = "https://api.curseforge.com/v1";
    private static final int MINECRAFT_GAME_ID = 432;
    private static final int MOD_CLASS_ID = 6;

    private final HttpJsonClient http = new HttpJsonClient();
    private final Supplier<String> apiKeySupplier;

    public CurseForgeClient(Supplier<String> apiKeySupplier) {
        this.apiKeySupplier = apiKeySupplier;
    }

    @Override
    public List<ModResult> search(SearchCriteria criteria) throws ApiException {
        String url = BASE_URL + "/mods/search?gameId=" + MINECRAFT_GAME_ID
                + "&classId=" + MOD_CLASS_ID
                + "&pageSize=" + criteria.limit()
                + "&sortField=2"
                + "&sortOrder=desc"
                + "&searchFilter=" + HttpJsonClient.enc(criteria.normalizedQuery());
        if (criteria.hasMinecraftVersion()) {
            url += "&gameVersion=" + HttpJsonClient.enc(criteria.minecraftVersion());
        }
        if (criteria.hasLoader()) {
            url += "&modLoaderType=" + loaderId(criteria.loader());
        }

        JsonNode root = http.get(url, headers());
        List<ModResult> results = new ArrayList<>();
        for (JsonNode item : root.path("data")) {
            String icon = "";
            if (item.path("logo").hasNonNull("url")) {
                icon = item.path("logo").path("url").asText();
            }
            results.add(new ModResult(
                    item.path("id").asText(),
                    item.path("slug").asText(),
                    item.path("name").asText(),
                    item.path("authors").isArray() && !item.path("authors").isEmpty()
                            ? item.path("authors").get(0).path("name").asText("Unknown")
                            : "Unknown",
                    item.path("summary").asText(),
                    icon,
                    item.path("links").path("websiteUrl").asText(""),
                    item.path("downloadCount").asLong(0),
                    ModSource.CURSEFORGE));
        }
        return results;
    }

    @Override
    public DownloadCandidate resolveDownload(ModResult mod, SearchCriteria criteria) throws ApiException {
        JsonNode file = firstFile(mod, criteria);
        String downloadUrl = file.path("downloadUrl").asText("");
        if (downloadUrl.isBlank()) {
            downloadUrl = BASE_URL + "/mods/" + mod.id() + "/files/" + file.path("id").asText() + "/download-url";
            JsonNode urlNode = http.get(downloadUrl, headers());
            downloadUrl = urlNode.path("data").asText("");
        }
        if (downloadUrl.isBlank()) {
            throw new ApiException("CurseForge did not provide a download URL for " + mod.title() + ".");
        }
        return new DownloadCandidate(mod, file.path("displayName").asText("Latest"),
                file.path("fileName").asText(mod.slug() + ".jar"),
                downloadUrl);
    }

    @Override
    public String latestVersionLabel(ModResult mod, SearchCriteria criteria) throws ApiException {
        return firstFile(mod, criteria).path("displayName").asText("Latest");
    }

    private JsonNode firstFile(ModResult mod, SearchCriteria criteria) throws ApiException {
        String url = BASE_URL + "/mods/" + mod.id() + "/files?pageSize=1";
        if (criteria.hasMinecraftVersion()) {
            url += "&gameVersion=" + HttpJsonClient.enc(criteria.minecraftVersion());
        }
        if (criteria.hasLoader()) {
            url += "&modLoaderType=" + loaderId(criteria.loader());
        }
        JsonNode files = http.get(url, headers()).path("data");
        if (!files.isArray() || files.isEmpty()) {
            throw new ApiException("No matching CurseForge files were found for " + mod.title() + ".");
        }
        return files.get(0);
    }

    private Map<String, String> headers() throws ApiException {
        String apiKey = apiKeySupplier.get();
        if (apiKey == null || apiKey.isBlank()) {
            throw new ApiException("CurseForge requires an API key. Add it in Settings.");
        }
        return Map.of("x-api-key", apiKey.trim());
    }

    private int loaderId(Loader loader) {
        return switch (loader) {
            case FORGE -> 1;
            case FABRIC -> 4;
            case QUILT -> 5;
            case NEOFORGE -> 6;
            case ANY -> 0;
        };
    }
}
