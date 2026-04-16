package com.nekova.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "users")
@EntityListeners(AuditingEntityListener.class)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String email;

    @Column(name = "password_hash")
    private String passwordHash;

    @Column(nullable = false)
    private String nickname;

    @Lob
    @Column(name = "avatar_url", columnDefinition = "LONGTEXT")
    private String avatarUrl;

    @Lob
    @Column(name = "cover_url", columnDefinition = "LONGTEXT")
    private String coverUrl;

    @Column(length = 1000)
    private String bio;

    @Column(length = 64)
    private String location;

    @Column(length = 64)
    private String industry;

    @Column(length = 128)
    private String education;

    @Column(name = "ip_address", length = 64)
    private String ipAddress;

    @Column(name = "ip_location", length = 64)
    private String ipLocation;

    @Column(name = "github_id", unique = true)
    private String githubId;

    @Column(name = "github_profile_url", length = 500)
    private String githubProfileUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}

