package com.nekova.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "user_behavior_daily_stats", uniqueConstraints = {
        @UniqueConstraint(name = "uk_daily_user_date", columnNames = {"user_id", "stat_date"})
})
public class UserBehaviorDailyStat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "stat_date", nullable = false)
    private LocalDate statDate;

    @Column(name = "online_seconds", nullable = false)
    private Integer onlineSeconds;

    @Column(name = "login_count", nullable = false)
    private Integer loginCount;

    @Column(name = "post_count", nullable = false)
    private Integer postCount;

    @Column(name = "comment_count", nullable = false)
    private Integer commentCount;

    @Column(name = "like_count", nullable = false)
    private Integer likeCount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
        if (onlineSeconds == null) {
            onlineSeconds = 0;
        }
        if (loginCount == null) {
            loginCount = 0;
        }
        if (postCount == null) {
            postCount = 0;
        }
        if (commentCount == null) {
            commentCount = 0;
        }
        if (likeCount == null) {
            likeCount = 0;
        }
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}

