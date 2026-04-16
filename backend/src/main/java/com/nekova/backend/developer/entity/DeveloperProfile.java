package com.nekova.backend.developer.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "developer_profiles")
@EntityListeners(AuditingEntityListener.class)
public class DeveloperProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Column(nullable = false)
    private Integer level;

    @Column(name = "total_xp", nullable = false)
    private Integer totalXp;

    @Column(name = "current_level_xp", nullable = false)
    private Integer currentLevelXp;

    @Column(name = "next_level_xp", nullable = false)
    private Integer nextLevelXp;

    @Column(name = "max_level", nullable = false)
    private Integer maxLevel;

    @Column(name = "rule_version", nullable = false)
    private String ruleVersion;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
