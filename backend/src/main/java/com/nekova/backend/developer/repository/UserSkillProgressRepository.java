package com.nekova.backend.developer.repository;

import com.nekova.backend.developer.entity.UserSkillProgress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserSkillProgressRepository extends JpaRepository<UserSkillProgress, Long> {
    List<UserSkillProgress> findByUserId(Long userId);

    Optional<UserSkillProgress> findByUserIdAndSkillId(Long userId, Long skillId);
}
