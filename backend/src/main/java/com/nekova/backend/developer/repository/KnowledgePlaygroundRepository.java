package com.nekova.backend.developer.repository;

import com.nekova.backend.developer.entity.KnowledgePlayground;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface KnowledgePlaygroundRepository extends JpaRepository<KnowledgePlayground, Long> {
    Optional<KnowledgePlayground> findByKnowledgeKeyAndIsActiveTrue(String knowledgeKey);

    List<KnowledgePlayground> findByIsActiveTrueOrderByIdDesc();
}

