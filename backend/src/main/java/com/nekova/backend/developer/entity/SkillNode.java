package com.nekova.backend.developer.entity;

import jakarta.persistence.*;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "skill_nodes")
public class SkillNode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "skill_key", nullable = false, unique = true)
    private String skillKey;

    @Column(nullable = false)
    private String name;

    @Column(name = "level_rank", nullable = false)
    private Integer levelRank;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "unlock_condition_json", columnDefinition = "json")
    private String unlockConditionJson;

    @Column(name = "ability_weight_json", columnDefinition = "json")
    private String abilityWeightJson;

    @Column(name = "resources_json", columnDefinition = "json")
    private String resourcesJson;

    @Column(name = "pos_x")
    private Integer posX;

    @Column(name = "pos_y")
    private Integer posY;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;
}

