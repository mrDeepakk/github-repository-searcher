package com.deepak.githubsearcher.dto;

import lombok.*;

import java.time.LocalDateTime;

/**
 * DTO returned by GET /api/github/repositories representing a stored
 * repository.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GithubRepositoryResponseDTO {

    private Long id;
    private Long githubId;
    private String name;
    private String description;
    private String owner;
    private String language;
    private Integer stars;
    private Integer forks;
    private LocalDateTime lastUpdated;
}
