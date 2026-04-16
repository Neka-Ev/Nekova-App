package com.nekova.backend.repository;

import com.nekova.backend.entity.PostCollection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

import java.util.List;

@Repository
public interface PostCollectionRepository extends JpaRepository<PostCollection, Long> {
    // 找出某个用户收藏过的所有记录
    List<PostCollection> findByUserIdOrderByCreatedAtDesc(Long userId);
    
    Optional<PostCollection> findByUserIdAndPostId(Long userId, Long postId);

    void deleteByPostId(Long postId);
}