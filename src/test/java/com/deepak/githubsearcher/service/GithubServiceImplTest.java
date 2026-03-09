package com.deepak.githubsearcher.service;

import com.deepak.githubsearcher.client.GithubApiClient;
import com.deepak.githubsearcher.dto.*;
import com.deepak.githubsearcher.entity.RepositoryEntity;
import com.deepak.githubsearcher.exception.CustomException;
import com.deepak.githubsearcher.repository.RepositoryEntityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link GithubServiceImpl}.
 * Uses Mockito to mock the GitHub API client and the repository layer.
 */
@ExtendWith(MockitoExtension.class)
class GithubServiceImplTest {

        @Mock
        private GithubApiClient githubApiClient;

        @Mock
        private RepositoryEntityRepository repositoryEntityRepository;

        @InjectMocks
        private GithubServiceImpl githubService;

        private GithubSearchRequestDTO searchRequest;
        private GithubApiItemDTO sampleItem;
        private GithubApiResponseDTO apiResponse;

        @BeforeEach
        void setUp() {
                searchRequest = GithubSearchRequestDTO.builder()
                                .query("spring boot")
                                .language("Java")
                                .sort("stars")
                                .build();

                GithubApiItemDTO.OwnerDTO owner = new GithubApiItemDTO.OwnerDTO("octocat");
                sampleItem = new GithubApiItemDTO(
                                12345L, "spring-boot", "Spring Boot framework",
                                owner, "Java", 50000, 20000, "2024-01-01T00:00:00Z");

                apiResponse = new GithubApiResponseDTO();
                apiResponse.setTotalCount(1);
                apiResponse.setItems(List.of(sampleItem));
        }

        @Test
        @DisplayName("searchAndSave: should save new repository when GitHub API returns results")
        void searchAndSave_successfulNewSave() {
                when(githubApiClient.searchRepositories("spring boot", "Java", "stars"))
                                .thenReturn(apiResponse);
                when(repositoryEntityRepository.findByGithubId(12345L))
                                .thenReturn(Optional.empty());
                when(repositoryEntityRepository.save(any(RepositoryEntity.class)))
                                .thenAnswer(inv -> inv.getArgument(0));

                String result = githubService.searchAndSave(searchRequest);

                assertThat(result).contains("saved successfully");
                assertThat(result).contains("New: 1");
                verify(repositoryEntityRepository, times(1)).save(any(RepositoryEntity.class));
        }

        @Test
        @DisplayName("searchAndSave: should update existing repository (upsert) when githubId already exists")
        void searchAndSave_updatesExistingRepository() {
                RepositoryEntity existingEntity = new RepositoryEntity();
                existingEntity.setId(1L);
                existingEntity.setGithubId(12345L);
                existingEntity.setName("old-name");

                when(githubApiClient.searchRepositories("spring boot", "Java", "stars"))
                                .thenReturn(apiResponse);
                when(repositoryEntityRepository.findByGithubId(12345L))
                                .thenReturn(Optional.of(existingEntity));
                when(repositoryEntityRepository.save(any(RepositoryEntity.class)))
                                .thenAnswer(inv -> inv.getArgument(0));

                String result = githubService.searchAndSave(searchRequest);

                assertThat(result).contains("Updated: 1");
                ArgumentCaptor<RepositoryEntity> captor = ArgumentCaptor.forClass(RepositoryEntity.class);
                verify(repositoryEntityRepository).save(captor.capture());
                assertThat(captor.getValue().getName()).isEqualTo("spring-boot");
        }

        @Test
        @DisplayName("searchAndSave: should return 'no repositories found' message when API returns empty list")
        void searchAndSave_emptyResults() {
                GithubApiResponseDTO emptyResponse = new GithubApiResponseDTO();
                emptyResponse.setTotalCount(0);
                emptyResponse.setItems(Collections.emptyList());

                when(githubApiClient.searchRepositories("spring boot", "Java", "stars"))
                                .thenReturn(emptyResponse);

                String result = githubService.searchAndSave(searchRequest);

                assertThat(result).containsIgnoringCase("No repositories found");
                verify(repositoryEntityRepository, never()).save(any());
        }

        @Test
        @DisplayName("searchAndSave: should propagate CustomException when GitHub API call fails")
        void searchAndSave_apiFailure_throwsCustomException() {
                when(githubApiClient.searchRepositories("spring boot", "Java", "stars"))
                                .thenThrow(new CustomException("Rate limit exceeded", HttpStatus.TOO_MANY_REQUESTS));

                assertThatThrownBy(() -> githubService.searchAndSave(searchRequest))
                                .isInstanceOf(CustomException.class)
                                .hasMessageContaining("Rate limit exceeded");

                verify(repositoryEntityRepository, never()).save(any());
        }

        @Test
        @DisplayName("getRepositories: should return filtered repositories sorted by stars")
        void getRepositories_withFilters_returnsSortedList() {
                RepositoryEntity repo1 = buildEntity(1L, 111L, "repo-1", "Java", 5000, 1000);
                RepositoryEntity repo2 = buildEntity(2L, 222L, "repo-2", "Java", 15000, 3000);

                when(repositoryEntityRepository.findAll(any(Specification.class)))
                                .thenReturn(List.of(repo1, repo2));

                List<GithubRepositoryResponseDTO> results = githubService.getRepositories("Java", 1000, "stars");

                assertThat(results).hasSize(2);
                // Should be sorted by stars descending
                assertThat(results.get(0).getStars()).isGreaterThan(results.get(1).getStars());
        }

        @Test
        @DisplayName("getRepositories: should return empty list when no repositories match filters")
        void getRepositories_noMatches_returnsEmptyList() {
                when(repositoryEntityRepository.findAll(any(Specification.class)))
                                .thenReturn(Collections.emptyList());

                List<GithubRepositoryResponseDTO> results = githubService.getRepositories("Kotlin", 99999, "forks");

                assertThat(results).isEmpty();
        }

        @Test
        @DisplayName("getRepositories: should return all repositories when no filters are applied")
        void getRepositories_noFilters_returnsAll() {
                RepositoryEntity repo = buildEntity(1L, 100L, "some-repo", "Python", 500, 100);

                when(repositoryEntityRepository.findAll(any(Specification.class)))
                                .thenReturn(List.of(repo));

                List<GithubRepositoryResponseDTO> results = githubService.getRepositories(null, null, null);

                assertThat(results).hasSize(1);
                assertThat(results.get(0).getName()).isEqualTo("some-repo");
        }

        private RepositoryEntity buildEntity(Long id, Long githubId, String name,
                        String language, int stars, int forks) {
                RepositoryEntity entity = new RepositoryEntity();
                entity.setId(id);
                entity.setGithubId(githubId);
                entity.setName(name);
                entity.setOwner("owner");
                entity.setLanguage(language);
                entity.setStars(stars);
                entity.setForks(forks);
                return entity;
        }
}
