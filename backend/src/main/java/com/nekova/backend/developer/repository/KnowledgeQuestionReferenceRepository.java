package com.nekova.backend.developer.repository;

import com.nekova.backend.developer.entity.KnowledgeQuestionReference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface KnowledgeQuestionReferenceRepository extends JpaRepository<KnowledgeQuestionReference, Long> {
    List<KnowledgeQuestionReference> findByQuestionIdInOrderByQuestionIdAscRefNoAsc(Collection<Long> questionIds);

    void deleteByQuestionIdIn(Collection<Long> questionIds);
}

