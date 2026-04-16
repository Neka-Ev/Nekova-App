package com.nekova.backend.developer.repository;

import com.nekova.backend.developer.entity.SkillNode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SkillNodeRepository extends JpaRepository<SkillNode, Long> {
    List<SkillNode> findByIsActiveTrueOrderByLevelRankAscIdAsc();

    Optional<SkillNode> findBySkillKey(String skillKey);
}

