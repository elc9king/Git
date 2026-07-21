package com.example.moddownloader.api;

import com.example.moddownloader.model.DownloadCandidate;
import com.example.moddownloader.model.ModDetails;
import com.example.moddownloader.model.ModResult;
import com.example.moddownloader.model.SearchCriteria;
import java.util.List;

public interface ModApiClient {
    List<ModResult> search(SearchCriteria criteria) throws ApiException;

    ModDetails details(ModResult mod) throws ApiException;

    DownloadCandidate resolveDownload(ModResult mod, SearchCriteria criteria) throws ApiException;

    String latestVersionLabel(ModResult mod, SearchCriteria criteria) throws ApiException;
}
