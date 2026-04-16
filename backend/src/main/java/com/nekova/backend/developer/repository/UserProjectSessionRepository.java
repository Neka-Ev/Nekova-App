package com.nekova.backend.developer.repository;

import com.nekova.backend.developer.entity.UserProjectSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserProjectSessionRepository extends JpaRepository<UserProjectSession, Long> {
    Optional<UserProjectSession> findTopByUserIdAndProjectIdOrderByIdDesc(Long userId, Long projectId);

    List<UserProjectSession> findByUserIdOrderByIdDesc(Long userId);
}

