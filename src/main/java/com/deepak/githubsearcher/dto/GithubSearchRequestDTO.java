package com.deepak.githubsearcher.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

/**
 * DTO for the POST /api/github/search request body.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GithubSearchRequestDTO {

    @NotBlank(message = "Query must not be blank")
    private String query;

    /**
     * Optional: filter by programming language (e.g., "Java", "Python").
     */
    private String language;

    /**
     * Optional: sort field. Accepted values: stars, forks, updated.
     * Defaults to stars if not provided.
     */
    private String sort;
}
