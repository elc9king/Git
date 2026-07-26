package com.example.moddownloader.api;

import com.example.moddownloader.model.DownloadCandidate;
import com.example.moddownloader.model.ModDetails;
import com.example.moddownloader.model.ModResult;
import com.example.moddownloader.model.ModSource;
import com.example.moddownloader.model.SearchCriteria;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ModrinthClient implements ModApiClient {
    private static final String BASE_URL = "https://api.modrinth.com/v2";
    private final HttpJsonClient http = new HttpJsonClient();

    @Override
    public List<ModResult> search(SearchCriteria criteria) throws ApiException {
        String facets = buildFacets(criteria);
        String url = BASE_URL + "/search?limit=" + criteria.limit()
                + "&index=downloads"
                + "&query=" + HttpJsonClient.enc(criteria.normalizedQuery())
                + "&facets=" + HttpJsonClient.enc(facets);
        JsonNode root = http.get(url, Map.of());
        List<ModResult> results = new ArrayList<>();
        for (JsonNode hit : root.path("hits")) {
            results.add(new ModResult(
                    hit.path("project_id").asText(),
                    hit.path("slug").asText(),
                    hit.path("title").asText(),
                    hit.path("author").asText("Unknown"),
                    hit.path("description").asText(),
                    hit.path("icon_url").asText(""),
                    "https://modrinth.com/mod/" + hit.path("slug").asText(),
                    "",
                    hit.path("downloads").asLong(0),
                    ModSource.MODRINTH));
        }
        return results;
    }

    @Override
    public ModDetails details(ModResult mod) throws ApiException {
        JsonNode project = http.get(BASE_URL + "/project/" + HttpJsonClient.enc(mod.id()), Map.of());
        return new ModDetails(
                withProjectLinks(mod, project),
                project.path("body").asText(mod.description()),
                project.path("source_url").asText(""),
                project.path("issues_url").asText(""),
                project.path("wiki_url").asText(""),
                toTextList(project.path("categories")),
                toTextList(project.path("game_versions")),
                toTextList(project.path("loaders")));
    }

    @Override
    public DownloadCandidate resolveDownload(ModResult mod, SearchCriteria criteria) throws ApiException {
        JsonNode version = firstVersion(mod, criteria);
        JsonNode selectedFile = null;
        for (JsonNode file : version.path("files")) {
            if (file.path("primary").asBoolean(false)) {
                selectedFile = file;
                break;
            }
        }
        if (selectedFile == null && version.path("files").isArray() && !version.path("files").isEmpty()) {
            selectedFile = version.path("files").get(0);
        }
        if (selectedFile == null || selectedFile.path("url").asText().isBlank()) {
            throw new ApiException("No downloadable file was found for " + mod.title() + ".");
        }
        return new DownloadCandidate(mod, version.path("name").asText("Latest"),
                selectedFile.path("filename").asText(mod.slug() + ".jar"),
                selectedFile.path("url").asText());
    }

    @Override
    public String latestVersionLabel(ModResult mod, SearchCriteria criteria) throws ApiException {
        JsonNode version = firstVersion(mod, criteria);
        return version.path("name").asText("Latest");
    }

    private JsonNode firstVersion(ModResult mod, SearchCriteria criteria) throws ApiException {
        StringBuilder url = new StringBuilder(BASE_URL)
                .append("/project/")
                .append(HttpJsonClient.enc(mod.id()))
                .append("/version?");
        if (criteria.hasLoader()) {
            url.append("loaders=").append(HttpJsonClient.enc("[\"" + criteria.loader().apiName() + "\"]")).append("&");
        }
        if (criteria.hasMinecraftVersion()) {
            url.append("game_versions=").append(HttpJsonClient.enc("[\"" + criteria.minecraftVersion() + "\"]")).append("&");
        }
        JsonNode versions = http.get(url.toString(), Map.of());
        if (!versions.isArray() || versions.isEmpty()) {
            throw new ApiException("No matching Modrinth versions were found for " + mod.title() + ".");
        }
        return versions.get(0);
    }

    private String buildFacets(SearchCriteria criteria) {
        List<String> groups = new ArrayList<>();
        groups.add("[\"project_type:" + criteria.safeContentType().modrinthType() + "\"]");
        if (criteria.hasLoader()) {
            groups.add("[\"categories:" + criteria.loader().apiName() + "\"]");
        }
        if (criteria.safeCategory().isFiltered()) {
            groups.add("[\"categories:" + criteria.safeCategory().modrinthCategory() + "\"]");
        }
        if (criteria.hasMinecraftVersion()) {
            groups.add("[\"versions:" + criteria.minecraftVersion() + "\"]");
        }
        return "[" + String.join(",", groups) + "]";
    }

    private ModResult withProjectLinks(ModResult mod, JsonNode project) {
        return new ModResult(
                mod.id(),
                mod.slug(),
                project.path("title").asText(mod.title()),
                mod.author(),
                project.path("description").asText(mod.description()),
                project.path("icon_url").asText(mod.iconUrl()),
                "https://modrinth.com/mod/" + project.path("slug").asText(mod.slug()),
                project.path("source_url").asText(mod.sourceUrl()),
                project.path("downloads").asLong(mod.downloads()),
                mod.source());
    }

    private List<String> toTextList(JsonNode node) {
        List<String> values = new ArrayList<>();
        if (node.isArray()) {
            for (JsonNode item : node) {
                values.add(item.asText());
            }
        }
        return values;
    }
}
