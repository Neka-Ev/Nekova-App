package com.nekova.backend.developer.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardResponse {

    private UserSummary user;
    private String selectedSkillId;
    private List<SkillNodeView> skillNodes;
    private List<SkillEdgeView> skillEdges;
    private List<ProjectCardView> projects;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserSummary {
        private Long id;
        private String title;
        private Integer level;
        private Integer xp;
        private Integer nextLevelXp;
        private Map<String, Integer> skills;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SkillNodeView {
        private String id;
        private String name;
        private Integer level;
        private String status;
        private Map<String, Integer> unlockCondition;
        private List<String> dependsOn;
        private Map<String, Double> abilityWeight;
        private Position position;
        private String description;
        private List<ResourceLink> resources;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Position {
        private Integer x;
        private Integer y;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ResourceLink {
        private String label;
        private String url;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SkillEdgeView {
        private String from;
        private String to;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProjectCardView {
        private String id;
        private String name;
        private Integer difficulty;
        private List<String> tags;
        private String status;
        private Boolean locked;
        private String unlockedAt;
        private String completedAt;
        private String lastChallengeAt;
    }
}

