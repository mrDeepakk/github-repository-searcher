package com.deepak.githubsearcher.client;

import com.deepak.githubsearcher.dto.GithubApiResponseDTO;
import com.deepak.githubsearcher.exception.CustomException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * HTTP client responsible for calling the GitHub Search Repositories API.
 *
 * <p>
 * GitHub API endpoint: GET https://api.github.com/search/repositories
 * <p>
 * Rate limits: 10 req/min unauthenticated, 30 req/min with token.
 */
@Component
@Slf4j
public class GithubApiClient {

    private final RestTemplate restTemplate;

    @Value("${github.api.base-url}")
    private String baseUrl;

    @Value("${github.api.token:}")
    private String apiToken;

    public GithubApiClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Search GitHub repositories.
     *
     * @param query    the search query string (e.g., "spring boot")
     * @param language optional language filter (e.g., "Java")
     * @param sort     sort order: stars | forks | updated
     * @return parsed {@link GithubApiResponseDTO} from GitHub
     * @throws CustomException on API errors or connectivity issues
     */
    public GithubApiResponseDTO searchRepositories(String query, String language, String sort) {
        String q = buildSearchQuery(query, language);
        String sortField = resolveSortField(sort);

        String url = UriComponentsBuilder
                .fromUriString(baseUrl + "/search/repositories")
                .queryParam("q", q)
                .queryParam("sort", sortField)
                .queryParam("order", "desc")
                .queryParam("per_page", 30)
                .toUriString();

        log.info("Calling GitHub API: {}", url);

        HttpHeaders headers = buildHeaders();
        HttpEntity<Void> requestEntity = new HttpEntity<>(headers);

        try {
            ResponseEntity<GithubApiResponseDTO> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    requestEntity,
                    GithubApiResponseDTO.class);

            GithubApiResponseDTO body = response.getBody();
            if (body == null) {
                log.warn("GitHub API returned null body for query: {}", q);
                throw new CustomException("GitHub API returned an empty response.",
                        HttpStatus.BAD_GATEWAY);
            }

            log.info("GitHub API returned {} results for query: {}", body.getTotalCount(), q);
            return body;

        } catch (HttpClientErrorException ex) {
            log.error("GitHub API client error: {} - {}", ex.getStatusCode(), ex.getResponseBodyAsString());
            if (ex.getStatusCode() == HttpStatus.FORBIDDEN) {
                throw new CustomException(
                        "GitHub API rate limit exceeded. Add a Personal Access Token in application.properties.",
                        HttpStatus.TOO_MANY_REQUESTS, ex);
            }
            if (ex.getStatusCode() == HttpStatus.UNPROCESSABLE_ENTITY) {
                throw new CustomException(
                        "Invalid search query sent to GitHub API: " + ex.getResponseBodyAsString(),
                        HttpStatus.BAD_REQUEST, ex);
            }
            throw new CustomException(
                    "GitHub API returned an error: " + ex.getMessage(),
                    HttpStatus.BAD_GATEWAY, ex);

        } catch (HttpServerErrorException ex) {
            log.error("GitHub API server error: {}", ex.getMessage());
            throw new CustomException(
                    "GitHub API is currently unavailable. Please try again later.",
                    HttpStatus.SERVICE_UNAVAILABLE, ex);

        } catch (ResourceAccessException ex) {
            log.error("GitHub API connection timeout/refused: {}", ex.getMessage());
            throw new CustomException(
                    "Could not connect to GitHub API. Check your network connection.",
                    HttpStatus.GATEWAY_TIMEOUT, ex);
        }
    }

    /**
     * Builds the GitHub search query string.
     * If language is provided, appends "language:Java" to the query.
     */
    private String buildSearchQuery(String query, String language) {
        StringBuilder q = new StringBuilder(query.trim());
        if (StringUtils.hasText(language)) {
            q.append("+language:").append(language.trim());
        }
        return q.toString();
    }

    /**
     * Resolves the sort field, defaulting to "stars" for unrecognized values.
     */
    private String resolveSortField(String sort) {
        if (sort == null)
            return "stars";
        return switch (sort.toLowerCase()) {
            case "forks" -> "forks";
            case "updated" -> "updated";
            default -> "stars";
        };
    }

    /**
     * Builds HTTP headers including optional Bearer token and GitHub API version.
     */
    private HttpHeaders buildHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Accept", "application/vnd.github+json");
        headers.set("X-GitHub-Api-Version", "2022-11-28");
        if (StringUtils.hasText(apiToken)) {
            headers.set("Authorization", "Bearer " + apiToken);
        }
        return headers;
    }
}
