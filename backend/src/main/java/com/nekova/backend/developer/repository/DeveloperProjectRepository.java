package com.nekova.backend.developer.repository;

import com.nekova.backend.developer.entity.DeveloperProject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DeveloperProjectRepository extends JpaRepository<DeveloperProject, Long> {
    List<DeveloperProject> findByIsActiveTrueOrderByDifficultyAscIdAsc();

    Optional<DeveloperProject> findByProjectKey(String projectKey);

    Optional<DeveloperProject> findFirstBySkillIdAndIsActiveTrue(Long skillId);

    boolean existsByProjectKey(String projectKey);
}
