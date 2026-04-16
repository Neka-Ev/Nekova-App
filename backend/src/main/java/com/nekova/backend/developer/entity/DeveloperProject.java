package com.nekova.backend.developer.entity;

import jakarta.persistence.*;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "projects")
public class DeveloperProject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "project_key", nullable = false, unique = true)
    private String projectKey;

    @Column(name = "skill_id")
    private Long skillId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private Integer difficulty;

    @Column(name = "demo_type", nullable = false)
    private String demoType;

    @Column(name = "tags_json", columnDefinition = "json")
    private String tagsJson;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;
}

