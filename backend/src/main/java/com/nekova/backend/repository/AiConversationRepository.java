package com.nekova.backend.repository;

import com.nekova.backend.entity.AiConversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AiConversationRepository extends JpaRepository<AiConversation, Long> {
    List<AiConversation> findByUserIdAndIsDeletedFalseOrderByUpdatedAtDesc(Long userId);
    List<AiConversation> findByUserId(Long userId);
}

