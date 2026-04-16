package com.nekova.backend.repository;

import com.nekova.backend.entity.UserFollow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserFollowRepository extends JpaRepository<UserFollow, Long> {

    // 查询 A 是否关注了 B (用于判断按钮是显示“关注”还是“已关注”)
    Optional<UserFollow> findByFollowerIdAndFollowingId(Long followerId, Long followingId);

    // 查询某个用户关注了多少人 (统计关注数)
    long countByFollowerId(Long followerId);

    // 查询某个用户有多少粉丝 (统计粉丝数)
    long countByFollowingId(Long followingId);

    // 查询某个用户关注的所有记录 (用于列出“他关注的人”)
    List<UserFollow> findByFollowerIdOrderByCreatedAtDesc(Long followerId);

    // 查询某个用户的所有粉丝记录 (用于列出“关注他的人”)
    List<UserFollow> findByFollowingIdOrderByCreatedAtDesc(Long followingId);
}