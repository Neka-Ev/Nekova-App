package com.nekova.backend.repository;

import com.nekova.backend.entity.PostLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PostLikeRepository extends JpaRepository<PostLike, Long> {
    // 根据帖子 ID 和用户 ID 查找点赞记录（用于检查是否已点赞）
    PostLike findByPostIdAndUserId(Long postId, Long userId);
    // 找出某个用户点赞过的所有记录，按时间倒序
    List<PostLike> findByUserIdOrderByCreatedAtDesc(Long userId);
    
    Optional<PostLike> findByUserIdAndPostId(Long userId, Long postId);

    void deleteByPostId(Long postId);

    long countByUserIdAndCreatedAtBetween(Long userId, LocalDateTime start, LocalDateTime end);
}