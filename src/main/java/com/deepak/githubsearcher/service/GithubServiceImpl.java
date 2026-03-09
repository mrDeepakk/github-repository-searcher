package com.deepak.githubsearcher.service;

import com.deepak.githubsearcher.client.GithubApiClient;
import com.deepak.githubsearcher.dto.GithubApiItemDTO;
import com.deepak.githubsearcher.dto.GithubApiResponseDTO;
import com.deepak.githubsearcher.dto.GithubRepositoryResponseDTO;
import com.deepak.githubsearcher.dto.GithubSearchRequestDTO;
import com.deepak.githubsearcher.entity.RepositoryEntity;
import com.deepak.githubsearcher.exception.CustomException;
import com.deepak.githubsearcher.repository.RepositoryEntityRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Implementation of {@link GithubService}.
 * Handles GitHub API integration, upsert logic, and dynamic repository
 * retrieval.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class GithubServiceImpl implements GithubService {

    private final GithubApiClient githubApiClient;
    private final RepositoryEntityRepository repository;

    @Override
    @Transactional
    public String searchAndSave(GithubSearchRequestDTO request) {
        log.info("Starting GitHub search: query='{}', language='{}', sort='{}'",
                request.getQuery(), request.getLanguage(), request.getSort());

        GithubApiResponseDTO apiResponse = githubApiClient.searchRepositories(
                request.getQuery(),
                request.getLanguage(),
                request.getSort());

        List<GithubApiItemDTO> items = apiResponse.getItems();
        if (items == null || items.isEmpty()) {
            log.info("No repositories found for query: {}", request.getQuery());
            return "No repositories found for the given search criteria.";
        }

        int savedCount = 0;
        int updatedCount = 0;

        for (GithubApiItemDTO item : items) {
            if (item.getId() == null || item.getName() == null) {
                log.warn("Skipping item with null id or name: {}", item);
                continue;
            }
            boolean isUpdate = upsert(item);
            if (isUpdate)
                updatedCount++;
            else
                savedCount++;
        }

        log.info("Completed upsert: {} new repositories saved, {} updated.", savedCount, updatedCount);
        return String.format("Repositories fetched and saved successfully. New: %d, Updated: %d.",
                savedCount, updatedCount);
    }

    /**
     * Upserts a single repository item.
     *
     * @return true if the record was updated (existing), false if it was newly
     *         inserted
     */
    private boolean upsert(GithubApiItemDTO item) {
        Optional<RepositoryEntity> existing = repository.findByGithubId(item.getId());
        RepositoryEntity entity = existing.orElse(new RepositoryEntity());

        entity.setGithubId(item.getId());
        entity.setName(item.getName());
        entity.setDescription(item.getDescription());
        entity.setOwner(item.getOwner() != null ? item.getOwner().getLogin() : "unknown");
        entity.setLanguage(item.getLanguage());
        entity.setStars(item.getStargazersCount() != null ? item.getStargazersCount() : 0);
        entity.setForks(item.getForksCount() != null ? item.getForksCount() : 0);
        entity.setLastUpdated(parseDateTime(item.getUpdatedAt()));

        repository.save(entity);
        return existing.isPresent();
    }

    @Override
    @Transactional(readOnly = true)
    public List<GithubRepositoryResponseDTO> getRepositories(String language, Integer minStars, String sort) {
        log.info("Fetching repositories with filters: language='{}', minStars={}, sort='{}'",
                language, minStars, sort);

        Specification<RepositoryEntity> spec = buildSpecification(language, minStars);
        List<RepositoryEntity> entities = repository.findAll(spec);

        if (entities.isEmpty()) {
            log.info("No repositories matched the given filters.");
            return List.of();
        }

        List<RepositoryEntity> sorted = applySorting(entities, sort);
        return sorted.stream().map(this::toResponseDTO).toList();
    }

    /**
     * Builds a JPA Specification for dynamic filtering by language and minimum
     * stars.
     */
    private Specification<RepositoryEntity> buildSpecification(String language, Integer minStars) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (StringUtils.hasText(language)) {
                predicates.add(cb.equal(
                        cb.lower(root.get("language")),
                        language.trim().toLowerCase()));
            }

            if (minStars != null && minStars >= 0) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("stars"), minStars));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    /**
     * Applies in-memory sorting after DB retrieval.
     * Using DB-level ORDER BY via Specification is equally valid but this keeps it
     * simple.
     */
    private List<RepositoryEntity> applySorting(List<RepositoryEntity> list, String sort) {
        if (sort == null) {
            return list.stream()
                    .sorted(Comparator.comparingInt(RepositoryEntity::getStars).reversed())
                    .toList();
        }
        return switch (sort.toLowerCase()) {
            case "forks" -> list.stream()
                    .sorted(Comparator.comparingInt(RepositoryEntity::getForks).reversed())
                    .toList();
            case "updated" -> list.stream()
                    .sorted(Comparator.comparing(RepositoryEntity::getLastUpdated,
                            Comparator.nullsLast(Comparator.reverseOrder())))
                    .toList();
            default -> list.stream()
                    .sorted(Comparator.comparingInt(RepositoryEntity::getStars).reversed())
                    .toList();
        };
    }

    private GithubRepositoryResponseDTO toResponseDTO(RepositoryEntity entity) {
        return GithubRepositoryResponseDTO.builder()
                .id(entity.getId())
                .githubId(entity.getGithubId())
                .name(entity.getName())
                .description(entity.getDescription())
                .owner(entity.getOwner())
                .language(entity.getLanguage())
                .stars(entity.getStars())
                .forks(entity.getForks())
                .lastUpdated(entity.getLastUpdated())
                .build();
    }

    /**
     * Parses GitHub's ISO-8601 timestamp string (e.g., "2023-04-01T12:00:00Z") to
     * LocalDateTime.
     */
    private LocalDateTime parseDateTime(String dateTimeStr) {
        if (!StringUtils.hasText(dateTimeStr)) {
            return null;
        }
        try {
            return OffsetDateTime.parse(dateTimeStr).toLocalDateTime();
        } catch (Exception ex) {
            log.warn("Could not parse date-time string '{}': {}", dateTimeStr, ex.getMessage());
            return null;
        }
    }
}
