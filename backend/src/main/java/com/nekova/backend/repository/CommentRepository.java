package com.nekova.backend.repository;

import com.nekova.backend.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {
    // Spring Data JPA 魔法：根据帖子ID查询所有评论，并按时间倒序排列
    List<Comment> findByPostIdOrderByCreatedAtDesc(Long postId);

    long countByPostId(Long postId);

    void deleteByPostId(Long postId);

    long countByAuthorIdAndCreatedAtBetween(Long authorId, LocalDateTime start, LocalDateTime end);
}