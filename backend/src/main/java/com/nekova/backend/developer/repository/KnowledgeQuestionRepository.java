package com.nekova.backend.developer.repository;

import com.nekova.backend.developer.entity.KnowledgeQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface KnowledgeQuestionRepository extends JpaRepository<KnowledgeQuestion, Long> {
    List<KnowledgeQuestion> findByKnowledgeIdOrderByQuestionNoAsc(Long knowledgeId);

    Optional<KnowledgeQuestion> findByKnowledgeIdAndQuestionNo(Long knowledgeId, Integer questionNo);

    void deleteByKnowledgeId(Long knowledgeId);
}

