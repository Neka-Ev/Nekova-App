package com.nekova.backend.developer.repository;

import com.nekova.backend.developer.entity.DeveloperAbility;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DeveloperAbilityRepository extends JpaRepository<DeveloperAbility, Long> {
    Optional<DeveloperAbility> findByUserId(Long userId);
}

