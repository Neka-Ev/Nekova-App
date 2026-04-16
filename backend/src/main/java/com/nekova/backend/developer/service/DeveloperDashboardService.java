package com.nekova.backend.developer.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nekova.backend.developer.dto.DashboardResponse;
import com.nekova.backend.developer.entity.*;
import com.nekova.backend.developer.repository.*;
import com.nekova.backend.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DeveloperDashboardService {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ObjectMapper objectMapper;
    private final DeveloperDbInitializeService developerDbInitializeService;
    private final DeveloperIdentityService identityService;
    private final DeveloperProfileRepository profileRepository;
    private final DeveloperAbilityRepository abilityRepository;
    private final SkillNodeRepository skillNodeRepository;
    private final SkillDependencyRepository skillDependencyRepository;
    private final UserSkillProgressRepository userSkillProgressRepository;
    private final DeveloperProjectRepository projectRepository;
    private final UserProjectSessionRepository userProjectSessionRepository;

    @Transactional
    public DashboardResponse getDashboard(Long userId) {
        User user = identityService.requireDeveloper(userId);
        developerDbInitializeService.developer_db_initialize(userId);

        DeveloperProfile profile = profileRepository.findByUserId(userId)
                .orElseGet(() -> DeveloperProfile.builder()
                        .userId(userId)
                        .level(1)
                        .totalXp(0)
                        .currentLevelXp(0)
                        .nextLevelXp(100)
                        .maxLevel(60)
                        .ruleVersion("v1")
                        .build());

        DeveloperAbility ability = abilityRepository.findByUserId(userId)
                .orElseGet(() -> DeveloperAbility.builder()
                        .userId(userId)
                        .coding(0)
                        .ai(0)
                        .systemDesign(0)
                        .theory(0)
                        .build());

        List<SkillNode> nodes = skillNodeRepository.findByIsActiveTrueOrderByLevelRankAscIdAsc();
        Map<Long, SkillNode> nodeById = nodes.stream().collect(Collectors.toMap(SkillNode::getId, Function.identity()));

        Map<Long, List<Long>> deps = new HashMap<>();
        for (SkillDependency dependency : skillDependencyRepository.findAllByOrderBySkillIdAscIdAsc()) {
            deps.computeIfAbsent(dependency.getSkillId(), key -> new ArrayList<>()).add(dependency.getDependsOnSkillId());
        }

        List<UserSkillProgress> progressRows = userSkillProgressRepository.findByUserId(userId);
        Map<Long, String> progressStatus = progressRows.stream()
                .collect(Collectors.toMap(UserSkillProgress::getSkillId, UserSkillProgress::getStatus, (a, b) -> b));

        Map<Long, String> derivedStatus = deriveNodeStatus(nodes, deps, progressStatus, ability);
        Map<Long, UserSkillProgress> progressBySkillId = syncUnlockProgress(userId, derivedStatus, progressRows);

        List<DashboardResponse.SkillNodeView> nodeViews = nodes.stream()
                .map(node -> toNodeView(node, deps.getOrDefault(node.getId(), Collections.emptyList()), derivedStatus.get(node.getId()), nodeById))
                .toList();

        List<DashboardResponse.SkillEdgeView> edgeViews = skillDependencyRepository.findAllByOrderBySkillIdAscIdAsc().stream()
                .map(edge -> DashboardResponse.SkillEdgeView.builder()
                        .from(Optional.ofNullable(nodeById.get(edge.getDependsOnSkillId())).map(SkillNode::getSkillKey).orElse(""))
                        .to(Optional.ofNullable(nodeById.get(edge.getSkillId())).map(SkillNode::getSkillKey).orElse(""))
                        .build())
                .toList();

        List<DashboardResponse.ProjectCardView> projects = buildProjectCards(userId, nodes, derivedStatus, progressBySkillId);

        Map<String, Integer> skills = new LinkedHashMap<>();
        skills.put("coding", normalizeAbility(ability.getCoding()));
        skills.put("ai", normalizeAbility(ability.getAi()));
        skills.put("system", normalizeAbility(ability.getSystemDesign()));
        skills.put("theory", normalizeAbility(ability.getTheory()));

        return DashboardResponse.builder()
                .user(DashboardResponse.UserSummary.builder()
                        .id(user.getId())
                        .title("AI Developer")
                        .level(Math.max(1, profile.getLevel()))
                        .xp(Math.max(0, profile.getTotalXp()))
                        .nextLevelXp(Math.max(100, profile.getNextLevelXp()))
                        .skills(skills)
                        .build())
                .selectedSkillId(null)
                .skillNodes(nodeViews)
                .skillEdges(edgeViews)
                .projects(projects)
                .build();
    }

    private List<DashboardResponse.ProjectCardView> buildProjectCards(
            Long userId,
            List<SkillNode> nodes,
            Map<Long, String> nodeStatus,
            Map<Long, UserSkillProgress> progressBySkillId
    ) {
        Map<Long, DeveloperProject> projectBySkillId = projectRepository.findByIsActiveTrueOrderByDifficultyAscIdAsc().stream()
                .filter(item -> item.getSkillId() != null)
                .collect(Collectors.toMap(DeveloperProject::getSkillId, Function.identity(), (a, b) -> a));

        Map<Long, UserProjectSession> latestSessionByProjectId = new LinkedHashMap<>();
        for (UserProjectSession session : userProjectSessionRepository.findByUserIdOrderByIdDesc(userId)) {
            if (!latestSessionByProjectId.containsKey(session.getProjectId())) {
                latestSessionByProjectId.put(session.getProjectId(), session);
            }
        }

        return nodes.stream().map(node -> {
            String status = nodeStatus.getOrDefault(node.getId(), "locked");
            DeveloperProject project = projectBySkillId.get(node.getId());
            UserSkillProgress progress = progressBySkillId.get(node.getId());

            List<String> tags;
            int difficulty;
            String name;
            if (project != null) {
                tags = parseStringList(project.getTagsJson());
                difficulty = project.getDifficulty() == null ? Math.max(1, node.getLevelRank()) : project.getDifficulty();
                name = project.getName();
            } else {
                tags = List.of(node.getName(), "Knowledge", "Training");
                difficulty = Math.max(1, node.getLevelRank());
                name = node.getName() + " 知识训练副本";
            }

            String resolvedStatus = mapNodeStatusToProjectStatus(status);
            if (project != null) {
                UserProjectSession latestSession = latestSessionByProjectId.get(project.getId());
                if (latestSession != null && latestSession.getStatus() != null && !latestSession.getStatus().isBlank()) {
                    resolvedStatus = normalizeProjectStatus(latestSession.getStatus(), resolvedStatus);
                }
            }

            return DashboardResponse.ProjectCardView.builder()
                    .id(node.getSkillKey())
                    .name(name)
                    .difficulty(Math.max(1, Math.min(5, difficulty)))
                    .tags(tags)
                    .status(resolvedStatus)
                    .locked("locked".equals(status))
                    .unlockedAt(formatTime(progress == null ? null : progress.getUnlockedAt()))
                    .completedAt(formatTime(progress == null ? null : progress.getCompletedAt()))
                    .lastChallengeAt(formatTime(resolveLastChallengeAt(project, latestSessionByProjectId)))
                    .build();
        }).toList();
    }

    private Map<Long, UserSkillProgress> syncUnlockProgress(
            Long userId,
            Map<Long, String> derivedStatus,
            List<UserSkillProgress> progressRows
    ) {
        Map<Long, UserSkillProgress> progressBySkillId = progressRows.stream()
                .collect(Collectors.toMap(UserSkillProgress::getSkillId, Function.identity(), (a, b) -> b));

        LocalDateTime now = LocalDateTime.now();
        for (Map.Entry<Long, String> entry : derivedStatus.entrySet()) {
            if (!"unlocked".equals(entry.getValue())) {
                continue;
            }

            Long skillId = entry.getKey();
            UserSkillProgress progress = progressBySkillId.get(skillId);
            if (progress == null) {
                UserSkillProgress created = userSkillProgressRepository.save(UserSkillProgress.builder()
                        .userId(userId)
                        .skillId(skillId)
                        .status("unlocked")
                        .unlockedAt(now)
                        .build());
                progressBySkillId.put(skillId, created);
                continue;
            }

            if ("completed".equals(progress.getStatus())) {
                continue;
            }

            boolean changed = false;
            if (!"unlocked".equals(progress.getStatus())) {
                progress.setStatus("unlocked");
                changed = true;
            }
            if (progress.getUnlockedAt() == null) {
                progress.setUnlockedAt(now);
                changed = true;
            }
            if (changed) {
                progressBySkillId.put(skillId, userSkillProgressRepository.save(progress));
            }
        }

        return progressBySkillId;
    }

    private LocalDateTime resolveLastChallengeAt(DeveloperProject project, Map<Long, UserProjectSession> latestSessionByProjectId) {
        if (project == null) {
            return null;
        }
        UserProjectSession latestSession = latestSessionByProjectId.get(project.getId());
        if (latestSession == null) {
            return null;
        }
        if (latestSession.getLastInteractedAt() != null) {
            return latestSession.getLastInteractedAt();
        }
        if (latestSession.getSubmittedAt() != null) {
            return latestSession.getSubmittedAt();
        }
        return latestSession.getStartedAt();
    }

    private String formatTime(LocalDateTime time) {
        if (time == null) {
            return null;
        }
        return time.format(TIME_FORMATTER);
    }

    private String normalizeProjectStatus(String raw, String fallback) {
        String normalized = String.valueOf(raw).toLowerCase(Locale.ROOT);
        if ("completed".equals(normalized)) {
            return "completed";
        }
        if ("in_progress".equals(normalized)) {
            return "in_progress";
        }
        if ("not_started".equals(normalized)) {
            return "not_started";
        }
        return fallback;
    }

    private String mapNodeStatusToProjectStatus(String status) {
        if ("completed".equals(status)) {
            return "completed";
        }
        if ("unlocked".equals(status)) {
            return "not_started";
        }
        return "locked";
    }

    private Map<Long, String> deriveNodeStatus(
            List<SkillNode> nodes,
            Map<Long, List<Long>> deps,
            Map<Long, String> progressStatus,
            DeveloperAbility ability
    ) {
        Map<Long, String> result = new LinkedHashMap<>();
        Map<String, Integer> profile = Map.of(
                "coding", normalizeAbility(ability.getCoding()),
                "ai", normalizeAbility(ability.getAi()),
                "system", normalizeAbility(ability.getSystemDesign()),
                "system_design", normalizeAbility(ability.getSystemDesign()),
                "theory", normalizeAbility(ability.getTheory())
        );

        for (SkillNode node : nodes) {
            String explicit = progressStatus.get(node.getId());
            if ("completed".equals(explicit)) {
                result.put(node.getId(), "completed");
                continue;
            }

            boolean meetsDeps = deps.getOrDefault(node.getId(), Collections.emptyList())
                    .stream().allMatch(depId -> "completed".equals(result.get(depId)) || "completed".equals(progressStatus.get(depId)));

            Map<String, Integer> unlockCondition = parseIntegerMap(node.getUnlockConditionJson());
            boolean meetsAbility = unlockCondition.entrySet().stream().allMatch(entry ->
                    profile.getOrDefault(entry.getKey().toLowerCase(Locale.ROOT), 0) >= entry.getValue());

            if (meetsDeps && meetsAbility) {
                result.put(node.getId(), "unlocked");
            } else {
                result.put(node.getId(), "locked");
            }
        }

        return result;
    }

    private DashboardResponse.SkillNodeView toNodeView(
            SkillNode node,
            List<Long> depIds,
            String status,
            Map<Long, SkillNode> nodeById
    ) {
        List<String> dependsOn = depIds.stream()
                .map(depId -> Optional.ofNullable(nodeById.get(depId)).map(SkillNode::getSkillKey).orElse(""))
                .filter(value -> !value.isBlank())
                .toList();

        return DashboardResponse.SkillNodeView.builder()
                .id(node.getSkillKey())
                .name(node.getName())
                .level(Math.max(1, node.getLevelRank() == null ? 1 : node.getLevelRank()))
                .status(status)
                .unlockCondition(parseIntegerMap(node.getUnlockConditionJson()))
                .dependsOn(dependsOn)
                .abilityWeight(parseDoubleMap(node.getAbilityWeightJson()))
                .position(DashboardResponse.Position.builder().x(node.getPosX()).y(node.getPosY()).build())
                .description(node.getDescription())
                .resources(parseResources(node.getResourcesJson()))
                .build();
    }

    private int normalizeAbility(Integer value) {
        if (value == null) {
            return 0;
        }
        return Math.max(0, Math.min(100, value));
    }

    private Map<String, Integer> parseIntegerMap(String raw) {
        if (raw == null || raw.isBlank()) {
            return Collections.emptyMap();
        }
        try {
            Map<String, Object> map = objectMapper.readValue(raw, new TypeReference<Map<String, Object>>() {});
            Map<String, Integer> result = new LinkedHashMap<>();
            for (Map.Entry<String, Object> entry : map.entrySet()) {
                result.put(entry.getKey(), Integer.parseInt(String.valueOf(entry.getValue())));
            }
            return result;
        } catch (Exception ignore) {
            return Collections.emptyMap();
        }
    }

    private Map<String, Double> parseDoubleMap(String raw) {
        if (raw == null || raw.isBlank()) {
            return Collections.emptyMap();
        }
        try {
            Map<String, Object> map = objectMapper.readValue(raw, new TypeReference<Map<String, Object>>() {});
            Map<String, Double> result = new LinkedHashMap<>();
            for (Map.Entry<String, Object> entry : map.entrySet()) {
                result.put(entry.getKey(), Double.parseDouble(String.valueOf(entry.getValue())));
            }
            return result;
        } catch (Exception ignore) {
            return Collections.emptyMap();
        }
    }

    private List<String> parseStringList(String raw) {
        if (raw == null || raw.isBlank()) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(raw, new TypeReference<List<String>>() {});
        } catch (Exception ignore) {
            return Collections.emptyList();
        }
    }

    private List<DashboardResponse.ResourceLink> parseResources(String raw) {
        if (raw == null || raw.isBlank()) {
            return Collections.emptyList();
        }
        try {
            List<Map<String, Object>> items = objectMapper.readValue(raw, new TypeReference<List<Map<String, Object>>>() {});
            return items.stream().map(item -> DashboardResponse.ResourceLink.builder()
                    .label(String.valueOf(item.getOrDefault("label", "")))
                    .url(String.valueOf(item.getOrDefault("url", "")))
                    .build()).toList();
        } catch (Exception ignore) {
            return Collections.emptyList();
        }
    }
}
