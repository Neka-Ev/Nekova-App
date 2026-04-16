package com.nekova.backend.developer.repository;

import com.nekova.backend.developer.entity.UserKnowledgeSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserKnowledgeSessionRepository extends JpaRepository<UserKnowledgeSession, Long> {
    Optional<UserKnowledgeSession> findTopByUserIdAndKnowledgeIdOrderByIdDesc(Long userId, Long knowledgeId);

    List<UserKnowledgeSession> findByUserIdAndKnowledgeIdOrderByIdDesc(Long userId, Long knowledgeId);

    List<UserKnowledgeSession> findByUserIdAndKnowledgeIdInOrderByIdDesc(Long userId, Collection<Long> knowledgeIds);

    List<UserKnowledgeSession> findByKnowledgeIdOrderByIdDesc(Long knowledgeId);

    boolean existsByUserIdAndKnowledgeId(Long userId, Long knowledgeId);
}
