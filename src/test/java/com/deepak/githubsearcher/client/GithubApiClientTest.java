package com.deepak.githubsearcher.client;

import com.deepak.githubsearcher.dto.GithubApiItemDTO;
import com.deepak.githubsearcher.dto.GithubApiResponseDTO;
import com.deepak.githubsearcher.exception.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.*;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link GithubApiClient}.
 * Mocks RestTemplate to verify request construction and error handling.
 */
@ExtendWith(MockitoExtension.class)
class GithubApiClientTest {

        @Mock
        private RestTemplate restTemplate;

        private GithubApiClient githubApiClient;

        @BeforeEach
        void setUp() {
                githubApiClient = new GithubApiClient(restTemplate);
                // Inject @Value fields via ReflectionTestUtils
                ReflectionTestUtils.setField(githubApiClient, "baseUrl", "https://api.github.com");
                ReflectionTestUtils.setField(githubApiClient, "apiToken", "");
        }

        @Test
        @DisplayName("searchRepositories: should return parsed response on successful GitHub API call")
        void searchRepositories_success() {
                GithubApiItemDTO.OwnerDTO owner = new GithubApiItemDTO.OwnerDTO("torvalds");
                GithubApiItemDTO item = new GithubApiItemDTO(
                                999L, "linux", "Linux kernel", owner, "C", 180000, 50000, "2024-06-01T00:00:00Z");

                GithubApiResponseDTO mockResponse = new GithubApiResponseDTO();
                mockResponse.setTotalCount(1);
                mockResponse.setItems(List.of(item));

                when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class),
                                eq(GithubApiResponseDTO.class)))
                                .thenReturn(ResponseEntity.ok(mockResponse));

                GithubApiResponseDTO result = githubApiClient.searchRepositories("linux", "C", "stars");

                assertThat(result).isNotNull();
                assertThat(result.getTotalCount()).isEqualTo(1);
                assertThat(result.getItems()).hasSize(1);
                assertThat(result.getItems().get(0).getName()).isEqualTo("linux");
        }

        @Test
        @DisplayName("searchRepositories: should return response with empty items list when no results found")
        void searchRepositories_emptyResults() {
                GithubApiResponseDTO emptyResponse = new GithubApiResponseDTO();
                emptyResponse.setTotalCount(0);
                emptyResponse.setItems(List.of());

                when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class),
                                eq(GithubApiResponseDTO.class)))
                                .thenReturn(ResponseEntity.ok(emptyResponse));

                GithubApiResponseDTO result = githubApiClient.searchRepositories("xyznonexistentquery123", null,
                                "stars");

                assertThat(result).isNotNull();
                assertThat(result.getItems()).isEmpty();
        }

        @Test
        @DisplayName("searchRepositories: should throw CustomException with 429 when GitHub returns 403 (rate limit)")
        void searchRepositories_rateLimitExceeded_throws429() {
                when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class),
                                eq(GithubApiResponseDTO.class)))
                                .thenThrow(HttpClientErrorException.create(
                                                HttpStatus.FORBIDDEN, "Forbidden", HttpHeaders.EMPTY,
                                                "rate limit exceeded".getBytes(), null));

                assertThatThrownBy(() -> githubApiClient.searchRepositories("spring", "Java", "stars"))
                                .isInstanceOf(CustomException.class)
                                .hasMessageContaining("rate limit");
        }

        @Test
        @DisplayName("searchRepositories: should throw CustomException with 400 when GitHub returns 422 (invalid query)")
        void searchRepositories_invalidQuery_throws400() {
                when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class),
                                eq(GithubApiResponseDTO.class)))
                                .thenThrow(HttpClientErrorException.create(
                                                HttpStatus.UNPROCESSABLE_ENTITY, "Unprocessable Entity",
                                                HttpHeaders.EMPTY, "invalid query".getBytes(), null));

                assertThatThrownBy(() -> githubApiClient.searchRepositories("", null, null))
                                .isInstanceOf(CustomException.class)
                                .hasMessageContaining("Invalid search query");
        }

        @Test
        @DisplayName("searchRepositories: should throw CustomException with 503 when GitHub server is unavailable")
        void searchRepositories_serverError_throws503() {
                when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class),
                                eq(GithubApiResponseDTO.class)))
                                .thenThrow(new HttpServerErrorException(HttpStatus.INTERNAL_SERVER_ERROR));

                assertThatThrownBy(() -> githubApiClient.searchRepositories("spring", "Java", "stars"))
                                .isInstanceOf(CustomException.class)
                                .hasMessageContaining("unavailable");
        }

        @Test
        @DisplayName("searchRepositories: should throw CustomException with 504 on connection timeout")
        void searchRepositories_connectionTimeout_throws504() {
                when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class),
                                eq(GithubApiResponseDTO.class)))
                                .thenThrow(new ResourceAccessException("Connection timed out"));

                assertThatThrownBy(() -> githubApiClient.searchRepositories("spring", "Java", "stars"))
                                .isInstanceOf(CustomException.class)
                                .hasMessageContaining("connect");
        }

        @Test
        @DisplayName("searchRepositories: should throw CustomException when API returns null body")
        void searchRepositories_nullBody_throwsBadGateway() {
                when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class),
                                eq(GithubApiResponseDTO.class)))
                                .thenReturn(ResponseEntity.ok(null));

                assertThatThrownBy(() -> githubApiClient.searchRepositories("spring", "Java", "stars"))
                                .isInstanceOf(CustomException.class)
                                .hasMessageContaining("empty response");
        }
}
