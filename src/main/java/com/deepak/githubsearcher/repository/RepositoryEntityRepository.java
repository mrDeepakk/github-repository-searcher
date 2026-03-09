package com.deepak.githubsearcher.repository;

import com.deepak.githubsearcher.entity.RepositoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Spring Data JPA repository for RepositoryEntity.
 * Supports standard CRUD and Specification-based dynamic filtering.
 */
@Repository
public interface RepositoryEntityRepository
        extends JpaRepository<RepositoryEntity, Long>,
        JpaSpecificationExecutor<RepositoryEntity> {

    /**
     * Find a repository by its GitHub ID (used for upsert logic).
     *
     * @param githubId the unique GitHub repository ID
     * @return an Optional containing the entity if found
     */
    Optional<RepositoryEntity> findByGithubId(Long githubId);
}
