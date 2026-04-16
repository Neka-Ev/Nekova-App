package com.nekova.backend.repository;

import com.nekova.backend.entity.Post;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

import java.time.LocalDateTime;

@Repository
public interface PostRepository extends JpaRepository<Post, Long> {

    // 1. 用于搜索：根据标题或内容模糊查询
    List<Post> findByTitleContainingIgnoreCaseOrContentContainingIgnoreCase(String title, String content, Sort sort);

    // 2. 用于关注频道：获取关注的人发布的帖子 (修改此处以匹配 PostService 的调用)
    List<Post> findAllByAuthorIdIn(List<Long> authorIds);

    // 3. 用于推荐频道：根据 ID 列表获取帖子
    List<Post> findAllByIdIn(List<Long> ids);

    // 4. 用于兜底：按热度排序
    List<Post> findTop50ByOrderByLikeCountDesc();
    // 继承了 JpaRepository，自动拥有增删改查方法
    long countByAuthorIdAndCreatedAtBetween(Long authorId, LocalDateTime start, LocalDateTime end);
}