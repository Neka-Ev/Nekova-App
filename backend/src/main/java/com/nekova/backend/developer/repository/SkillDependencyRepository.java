package com.nekova.backend.developer.repository;

import com.nekova.backend.developer.entity.SkillDependency;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SkillDependencyRepository extends JpaRepository<SkillDependency, Long> {
    List<SkillDependency> findAllByOrderBySkillIdAscIdAsc();

    boolean existsBySkillIdAndDependsOnSkillId(Long skillId, Long dependsOnSkillId);
}
