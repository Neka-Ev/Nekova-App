package com.nekova.backend.developer.repository;

import com.nekova.backend.developer.entity.UserKnowledgeAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserKnowledgeAnswerRepository extends JpaRepository<UserKnowledgeAnswer, Long> {
    Optional<UserKnowledgeAnswer> findBySessionIdAndQuestionId(Long sessionId, Long questionId);

    List<UserKnowledgeAnswer> findBySessionIdOrderByQuestionIdAsc(Long sessionId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from UserKnowledgeAnswer a where a.sessionId in :sessionIds")
    int bulkDeleteBySessionIdIn(@Param("sessionIds") Collection<Long> sessionIds);
}
