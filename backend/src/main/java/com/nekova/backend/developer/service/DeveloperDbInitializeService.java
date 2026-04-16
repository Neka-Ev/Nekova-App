package com.nekova.backend.developer.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nekova.backend.developer.entity.*;
import com.nekova.backend.developer.repository.*;
import com.nekova.backend.entity.Role;
import com.nekova.backend.entity.User;
import com.nekova.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
@RequiredArgsConstructor
public class DeveloperDbInitializeService {

    private final ObjectMapper objectMapper;
    private final UserRepository userRepository;
    private final SkillNodeRepository skillNodeRepository;
    private final SkillDependencyRepository skillDependencyRepository;
    private final DeveloperProjectRepository projectRepository;
    private final DeveloperProfileRepository profileRepository;
    private final DeveloperAbilityRepository abilityRepository;
    private final UserSkillProgressRepository userSkillProgressRepository;

    @Transactional
    public void developer_db_initialize(Long userId) {
        if (userId == null) {
            throw new ResponseStatusException(BAD_REQUEST, "userId is required");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "User not found"));

        if (user.getRole() != Role.DEVELOPER) {
            throw new ResponseStatusException(BAD_REQUEST, "developer_db_initialize only supports DEVELOPER role");
        }

        Map<String, SkillNode> seedNodes = ensureBaseSkillSeeds();
        ensureBaseDependencies(seedNodes);
        ensureBaseProjects(seedNodes);

        ensureUserProfile(userId);
        ensureUserAbilities(userId);
        ensureUserSkillProgress(userId, seedNodes.values());
    }

    private Map<String, SkillNode> ensureBaseSkillSeeds() {
        Map<String, SkillSeed> seeds = new LinkedHashMap<>();
        seeds.put("python", new SkillSeed("python", "Python", 1, "Python 基础语法与工程实践。", mapOf(), mapOfDouble("coding", 0.6, "theory", 0.4), 12, 18));
        seeds.put("fastapi", new SkillSeed("fastapi", "FastAPI", 2, "后端接口开发与联调流程。", mapOf("coding", 20), mapOfDouble("coding", 0.5, "system", 0.3, "ai", 0.2), 34, 30));
        seeds.put("rag", new SkillSeed("rag", "RAG", 3, "检索增强生成流程与文档问答。", mapOf("ai", 25), mapOfDouble("ai", 0.5, "system", 0.3, "theory", 0.2), 56, 42));
        seeds.put("agent", new SkillSeed("agent", "Agent", 3, "Agent 任务编排与工具调用。", mapOf("ai", 30, "coding", 25), mapOfDouble("ai", 0.4, "coding", 0.3, "system", 0.3), 56, 20));

        Map<String, SkillNode> result = new LinkedHashMap<>();
        for (SkillSeed seed : seeds.values()) {
            SkillNode node = skillNodeRepository.findBySkillKey(seed.skillKey)
                    .orElseGet(() -> skillNodeRepository.save(SkillNode.builder()
                            .skillKey(seed.skillKey)
                            .name(seed.name)
                            .levelRank(seed.levelRank)
                            .description(seed.description)
                            .unlockConditionJson(toJson(seed.unlockCondition))
                            .abilityWeightJson(toJson(seed.abilityWeight))
                            .resourcesJson("[]")
                            .posX(seed.posX)
                            .posY(seed.posY)
                            .isActive(true)
                            .build()));
            result.put(seed.skillKey, node);
        }
        return result;
    }

    private void ensureBaseDependencies(Map<String, SkillNode> nodeByKey) {
        createDependencyIfAbsent(nodeByKey.get("fastapi"), nodeByKey.get("python"));
        createDependencyIfAbsent(nodeByKey.get("rag"), nodeByKey.get("fastapi"));
        createDependencyIfAbsent(nodeByKey.get("agent"), nodeByKey.get("fastapi"));
    }

    private void createDependencyIfAbsent(SkillNode skill, SkillNode dependsOn) {
        if (skill == null || dependsOn == null) {
            return;
        }
        if (skillDependencyRepository.existsBySkillIdAndDependsOnSkillId(skill.getId(), dependsOn.getId())) {
            return;
        }
        skillDependencyRepository.save(SkillDependency.builder()
                .skillId(skill.getId())
                .dependsOnSkillId(dependsOn.getId())
                .build());
    }

    private void ensureBaseProjects(Map<String, SkillNode> nodeByKey) {
        for (Map.Entry<String, SkillNode> entry : nodeByKey.entrySet()) {
            String skillKey = entry.getKey();
            SkillNode node = entry.getValue();
            if (projectRepository.existsByProjectKey(skillKey)) {
                continue;
            }
            projectRepository.save(DeveloperProject.builder()
                    .projectKey(skillKey)
                    .skillId(node.getId())
                    .name(node.getName() + " 知识训练副本")
                    .difficulty(Math.max(1, Math.min(5, node.getLevelRank() == null ? 1 : node.getLevelRank())))
                    .demoType("none")
                    .tagsJson(toJson(List.of(node.getName(), "Knowledge", "Training")))
                    .isActive(true)
                    .build());
        }
    }

    private void ensureUserProfile(Long userId) {
        profileRepository.findByUserId(userId).orElseGet(() -> profileRepository.save(DeveloperProfile.builder()
                .userId(userId)
                .level(1)
                .totalXp(0)
                .currentLevelXp(0)
                .nextLevelXp(100)
                .maxLevel(60)
                .ruleVersion("v1")
                .build()));
    }

    private void ensureUserAbilities(Long userId) {
        abilityRepository.findByUserId(userId).orElseGet(() -> abilityRepository.save(DeveloperAbility.builder()
                .userId(userId)
                .coding(0)
                .ai(0)
                .systemDesign(0)
                .theory(0)
                .build()));
    }

    private void ensureUserSkillProgress(Long userId, Collection<SkillNode> nodes) {
        Map<Long, List<Long>> deps = new HashMap<>();
        for (SkillDependency dependency : skillDependencyRepository.findAllByOrderBySkillIdAscIdAsc()) {
            deps.computeIfAbsent(dependency.getSkillId(), key -> new ArrayList<>()).add(dependency.getDependsOnSkillId());
        }

        for (SkillNode node : nodes) {
            UserSkillProgress progress = userSkillProgressRepository.findByUserIdAndSkillId(userId, node.getId())
                    .orElseGet(() -> UserSkillProgress.builder()
                            .userId(userId)
                            .skillId(node.getId())
                            .status("locked")
                            .build());

            if (progress.getId() != null) {
                continue;
            }

            boolean root = deps.getOrDefault(node.getId(), Collections.emptyList()).isEmpty();
            Map<String, Integer> unlockCondition = parseIntegerMap(node.getUnlockConditionJson());
            if (root && unlockCondition.isEmpty()) {
                progress.setStatus("unlocked");
                progress.setUnlockedAt(LocalDateTime.now());
            } else {
                progress.setStatus("locked");
            }
            userSkillProgressRepository.save(progress);
        }
    }

    private Map<String, Integer> parseIntegerMap(String raw) {
        if (raw == null || raw.isBlank()) {
            return Collections.emptyMap();
        }
        try {
            Map<String, Object> map = objectMapper.readValue(raw, Map.class);
            Map<String, Integer> result = new LinkedHashMap<>();
            for (Map.Entry<String, Object> entry : map.entrySet()) {
                result.put(entry.getKey(), Integer.parseInt(String.valueOf(entry.getValue())));
            }
            return result;
        } catch (Exception ignore) {
            return Collections.emptyMap();
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }

    private Map<String, Integer> mapOf() {
        return Collections.emptyMap();
    }

    private Map<String, Integer> mapOf(String k1, Integer v1) {
        Map<String, Integer> map = new LinkedHashMap<>();
        map.put(k1, v1);
        return map;
    }

    private Map<String, Integer> mapOf(String k1, Integer v1, String k2, Integer v2) {
        Map<String, Integer> map = new LinkedHashMap<>();
        map.put(k1, v1);
        map.put(k2, v2);
        return map;
    }

    private Map<String, Double> mapOfDouble(String k1, Double v1, String k2, Double v2) {
        Map<String, Double> map = new LinkedHashMap<>();
        map.put(k1, v1);
        map.put(k2, v2);
        return map;
    }

    private Map<String, Double> mapOfDouble(String k1, Double v1, String k2, Double v2, String k3, Double v3) {
        Map<String, Double> map = new LinkedHashMap<>();
        map.put(k1, v1);
        map.put(k2, v2);
        map.put(k3, v3);
        return map;
    }

    private record SkillSeed(
            String skillKey,
            String name,
            Integer levelRank,
            String description,
            Map<String, Integer> unlockCondition,
            Map<String, Double> abilityWeight,
            Integer posX,
            Integer posY
    ) {
    }
}
