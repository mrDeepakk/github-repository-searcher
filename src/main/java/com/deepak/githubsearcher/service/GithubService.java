package com.deepak.githubsearcher.service;

import com.deepak.githubsearcher.dto.GithubRepositoryResponseDTO;
import com.deepak.githubsearcher.dto.GithubSearchRequestDTO;

import java.util.List;

/**
 * Service contract for GitHub repository operations.
 */
public interface GithubService {

    /**
     * Search GitHub repositories using the provided criteria,
     * then persist (upsert) the results into the local database.
     *
     * @param request the search parameters (query, language, sort)
     * @return a success message
     */
    String searchAndSave(GithubSearchRequestDTO request);

    /**
     * Retrieve repositories from the local database with optional filters.
     *
     * @param language optional language filter
     * @param minStars optional minimum star count filter
     * @param sort     sort field: stars | forks | updated
     * @return filtered list of repositories
     */
    List<GithubRepositoryResponseDTO> getRepositories(String language, Integer minStars, String sort);
}
