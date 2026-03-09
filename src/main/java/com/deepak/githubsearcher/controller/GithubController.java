package com.deepak.githubsearcher.controller;

import com.deepak.githubsearcher.dto.GithubRepositoryResponseDTO;
import com.deepak.githubsearcher.dto.GithubSearchRequestDTO;
import com.deepak.githubsearcher.service.GithubService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST controller exposing GitHub repository search and retrieval endpoints.
 */
@RestController
@RequestMapping("/api/github")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "GitHub Repository API", description = "Search and retrieve GitHub repositories")
public class GithubController {

        private final GithubService githubService;

        @PostMapping("/search")
        @Operation(summary = "Search GitHub repositories", description = "Calls the GitHub Search API, fetches repositories matching the query, "
                        +
                        "and persists them to the local PostgreSQL database using upsert logic.", requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json", schema = @Schema(implementation = GithubSearchRequestDTO.class), examples = @ExampleObject(value = """
                                        {
                                          "query": "spring boot",
                                          "language": "Java",
                                          "sort": "stars"
                                        }
                                        """))), responses = {
                                        @ApiResponse(responseCode = "200", description = "Repositories fetched and saved successfully"),
                                        @ApiResponse(responseCode = "400", description = "Invalid request body"),
                                        @ApiResponse(responseCode = "429", description = "GitHub API rate limit exceeded"),
                                        @ApiResponse(responseCode = "502", description = "GitHub API error")
                        })
        public ResponseEntity<Map<String, String>> searchRepositories(
                        @Valid @RequestBody GithubSearchRequestDTO request) {

                log.info("POST /api/github/search - query: '{}', language: '{}', sort: '{}'",
                                request.getQuery(), request.getLanguage(), request.getSort());

                String message = githubService.searchAndSave(request);
                return ResponseEntity.ok(Map.of("message", message));
        }

        @GetMapping("/repositories")
        @Operation(summary = "Retrieve stored repositories", description = "Returns repositories from the local database filtered by language, "
                        +
                        "minimum star count, and sorted by the specified field.", parameters = {
                                        @Parameter(name = "language", description = "Filter by programming language (e.g., Java)"),
                                        @Parameter(name = "minStars", description = "Minimum number of stars"),
                                        @Parameter(name = "sort", description = "Sort by: stars | forks | updated (default: stars)")
                        }, responses = {
                                        @ApiResponse(responseCode = "200", description = "List of matching repositories"),
                                        @ApiResponse(responseCode = "500", description = "Unexpected server error")
                        })
        public ResponseEntity<List<GithubRepositoryResponseDTO>> getRepositories(
                        @RequestParam(required = false) String language,
                        @RequestParam(required = false) Integer minStars,
                        @RequestParam(required = false, defaultValue = "stars") String sort) {

                log.info("GET /api/github/repositories - language: '{}', minStars: {}, sort: '{}'",
                                language, minStars, sort);

                List<GithubRepositoryResponseDTO> repositories = githubService.getRepositories(language, minStars,
                                sort);

                return ResponseEntity.ok(repositories);
        }
}
