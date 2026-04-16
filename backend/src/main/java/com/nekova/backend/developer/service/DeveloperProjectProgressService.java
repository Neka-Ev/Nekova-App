package com.nekova.backend.developer.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nekova.backend.developer.dto.ApiAckResponse;
import com.nekova.backend.developer.dto.ProjectSessionCompleteRequest;
import com.nekova.backend.developer.dto.ProjectConfigResponse;
import com.nekova.backend.developer.dto.StepCompletionRequest;
import com.nekova.backend.developer.dto.StepRewardRequest;
import com.nekova.backend.developer.entity.*;
import com.nekova.backend.developer.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
@RequiredArgsConstructor
public class DeveloperProjectProgressService {

    private final ObjectMapper objectMapper;
    private final DeveloperIdentityService identityService;
    private final DeveloperDbInitializeService developerDbInitializeService;
    private final SkillNodeRepository skillNodeRepository;
    private final DeveloperProjectRepository projectRepository;
    private final UserProjectSessionRepository sessionRepository;
    private final RewardLedgerRepository rewardLedgerRepository;
    private final DeveloperProfileRepository profileRepository;
    private final DeveloperAbilityRepository abilityRepository;
    private final XpLogRepository xpLogRepository;
    private final UserSkillProgressRepository userSkillProgressRepository;
    private final SkillDependencyRepository skillDependencyRepository;

    public ProjectConfigResponse loadProjectConfig(Long userId, String skillId) {
        identityService.requireDeveloper(userId);
        developerDbInitializeService.developer_db_initialize(userId);

        SkillNode skill = skillNodeRepository.findBySkillKey(skillId)
                .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "Unknown skillId: " + skillId));

        DeveloperProject project = projectRepository.findFirstBySkillIdAndIsActiveTrue(skill.getId())
                .or(() -> projectRepository.findByProjectKey(skillId))
                .orElse(null);

        String projectName = project == null ? (skill.getName() + " 项目副本") : project.getName();
        String demoType = project == null ? "none" : project.getDemoType();

        String sessionStatus = "not_started";
        Integer currentStepNo = null;
        String sessionStateJson = null;
        if (project != null) {
            Optional<UserProjectSession> latestSession = sessionRepository.findTopByUserIdAndProjectIdOrderByIdDesc(userId, project.getId());
            if (latestSession.isPresent()) {
                sessionStatus = latestSession.get().getStatus();
                currentStepNo = latestSession.get().getCurrentStepNo();
                sessionStateJson = latestSession.get().getSessionStateJson();
            }
        }

        String skillProgressStatus = userSkillProgressRepository.findByUserIdAndSkillId(userId, skill.getId())
                .map(UserSkillProgress::getStatus)
                .orElse("locked");

        return ProjectConfigResponse.builder()
                .id(skillId)
                .skill(skillId)
                .projectName(projectName)
                .demoType(demoType)
                .sessionStatus(sessionStatus)
                .skillProgressStatus(skillProgressStatus)
                .currentStepNo(currentStepNo)
                .sessionStateJson(sessionStateJson)
                .placeholder(true)
                .message("Phase-1 placeholder: project config is wired, step schema and Agent-driven content will be connected in next phase.")
                .steps(Collections.emptyList())
                .build();
    }

    @Transactional
    public ApiAckResponse submitStepCompletion(StepCompletionRequest request) {
        Long userId = request.getUserId();
        identityService.requireDeveloper(userId);
        developerDbInitializeService.developer_db_initialize(userId);

        if (!Boolean.TRUE.equals(request.getPassed())) {
            Map<String, Object> failedData = new LinkedHashMap<>();
            failedData.put("passed", false);
            return ApiAckResponse.builder()
                    .ok(true)
                    .message("Step submitted as failed; no progression update applied.")
                    .data(failedData)
                    .build();
        }

        SkillNode skill = skillNodeRepository.findBySkillKey(request.getSkillId())
                .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "Unknown skillId: " + request.getSkillId()));

        DeveloperProject project = projectRepository.findFirstBySkillIdAndIsActiveTrue(skill.getId())
                .or(() -> projectRepository.findByProjectKey(request.getSkillId()))
                .orElseGet(() -> projectRepository.save(DeveloperProject.builder()
                        .projectKey(request.getSkillId())
                        .skillId(skill.getId())
                        .name(skill.getName() + " 项目副本")
                        .difficulty(Math.max(1, skill.getLevelRank() == null ? 1 : skill.getLevelRank()))
                        .demoType("none")
                        .tagsJson("[]")
                        .isActive(true)
                        .build()));

        UserProjectSession session = sessionRepository.findTopByUserIdAndProjectIdOrderByIdDesc(userId, project.getId())
                .orElseGet(() -> UserProjectSession.builder()
                        .userId(userId)
                        .projectId(project.getId())
                        .status("not_started")
                        .score(BigDecimal.ZERO)
                        .startedAt(LocalDateTime.now())
                        .build());

        boolean finalStep = Boolean.TRUE.equals(request.getFinalStep());
        Integer nextStepNo = request.getNextStepNo() != null ? request.getNextStepNo() : inferNextStepNo(request.getStepId());

        session.setStatus(finalStep ? "completed" : "in_progress");
        session.setCurrentStepNo(nextStepNo);
        session.setLastInteractedAt(LocalDateTime.now());
        if (request.getSessionStateJson() != null) {
            session.setSessionStateJson(request.getSessionStateJson());
        }
        if (finalStep) {
            session.setSubmittedAt(LocalDateTime.now());
            markSkillCompletedAndUnlock(userId, skill);
        }
        sessionRepository.save(session);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("projectId", project.getProjectKey());
        data.put("sessionId", session.getId());
        data.put("status", session.getStatus());
        data.put("currentStepNo", session.getCurrentStepNo());
        data.put("skillProgressUpdated", finalStep);

        return ApiAckResponse.builder()
                .ok(true)
                .message("Step completion accepted")
                .data(data)
                .build();
    }

    @Transactional
    public ApiAckResponse completeProjectSession(ProjectSessionCompleteRequest request) {
        Long userId = request.getUserId();
        identityService.requireDeveloper(userId);
        developerDbInitializeService.developer_db_initialize(userId);

        SkillNode skill = skillNodeRepository.findBySkillKey(request.getSkillId())
                .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "Unknown skillId: " + request.getSkillId()));

        DeveloperProject project = projectRepository.findFirstBySkillIdAndIsActiveTrue(skill.getId())
                .or(() -> projectRepository.findByProjectKey(request.getSkillId()))
                .orElseGet(() -> projectRepository.save(DeveloperProject.builder()
                        .projectKey(request.getSkillId())
                        .skillId(skill.getId())
                        .name(skill.getName() + " 项目副本")
                        .difficulty(Math.max(1, skill.getLevelRank() == null ? 1 : skill.getLevelRank()))
                        .demoType("none")
                        .tagsJson("[]")
                        .isActive(true)
                        .build()));

        UserProjectSession session = sessionRepository.findTopByUserIdAndProjectIdOrderByIdDesc(userId, project.getId())
                .orElseGet(() -> UserProjectSession.builder()
                        .userId(userId)
                        .projectId(project.getId())
                        .status("not_started")
                        .score(BigDecimal.ZERO)
                        .startedAt(LocalDateTime.now())
                        .build());

        session.setStatus("completed");
        session.setCurrentStepNo(request.getNextStepNo() != null ? request.getNextStepNo() : 1);
        session.setSubmittedAt(LocalDateTime.now());
        session.setLastInteractedAt(LocalDateTime.now());
        session.setSessionStateJson(request.getSessionStateJson());
        sessionRepository.save(session);

        markSkillCompletedAndUnlock(userId, skill);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("projectId", project.getProjectKey());
        data.put("sessionId", session.getId());
        data.put("status", session.getStatus());
        data.put("currentStepNo", session.getCurrentStepNo());

        return ApiAckResponse.builder()
                .ok(true)
                .message("Project session completed")
                .data(data)
                .build();
    }

    @Transactional
    public ApiAckResponse submitStepReward(StepRewardRequest request) {
        Long userId = request.getUserId();
        identityService.requireDeveloper(userId);
        developerDbInitializeService.developer_db_initialize(userId);

        String idempotencyKey = String.format("project_step:%d:%s:%s", userId, request.getSkillId(), request.getStepId());
        if (rewardLedgerRepository.existsByIdempotencyKey(idempotencyKey)) {
            return ApiAckResponse.builder()
                    .ok(true)
                    .message("Reward already applied (idempotent)")
                    .data(Map.of("applied", false, "idempotencyKey", idempotencyKey))
                    .build();
        }

        DeveloperAbility ability = abilityRepository.findByUserId(userId)
                .orElseGet(() -> DeveloperAbility.builder()
                        .userId(userId)
                        .coding(0)
                        .ai(0)
                        .systemDesign(0)
                        .theory(0)
                        .build());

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

        String abilityName = request.getReward().getAbility().toLowerCase(Locale.ROOT);
        int requestedGain = Math.max(0, request.getReward().getXp());
        int actualGain = applyAbilityGain(ability, abilityName, requestedGain);

        abilityRepository.save(ability);

        int totalXp = Math.max(0, profile.getTotalXp()) + actualGain;
        int maxLevel = profile.getMaxLevel() == null || profile.getMaxLevel() < 1 ? 60 : profile.getMaxLevel();
        int level = Math.min((totalXp / 100) + 1, maxLevel);

        profile.setTotalXp(totalXp);
        profile.setCurrentLevelXp(totalXp % 100);
        profile.setNextLevelXp(level >= maxLevel ? 0 : level * 100);
        profile.setLevel(level);
        profileRepository.save(profile);

        rewardLedgerRepository.save(RewardLedger.builder()
                .userId(userId)
                .sourceType("project_step")
                .sourceId(request.getSkillId() + ":" + request.getStepId())
                .rewardPayloadJson(toJson(Map.of("ability", abilityName, "requestedXp", requestedGain, "actualXp", actualGain)))
                .idempotencyKey(idempotencyKey)
                .build());

        xpLogRepository.save(XpLog.builder()
                .userId(userId)
                .changeAmount(actualGain)
                .reason("Project step reward")
                .sourceType("project_step")
                .sourceId(request.getSkillId() + ":" + request.getStepId())
                .build());

        return ApiAckResponse.builder()
                .ok(true)
                .message("Reward applied")
                .data(Map.of(
                        "applied", true,
                        "idempotencyKey", idempotencyKey,
                        "actualXp", actualGain,
                        "level", profile.getLevel(),
                        "totalXp", profile.getTotalXp()
                ))
                .build();
    }

    private Integer parseStepNo(String stepId) {
        try {
            return Integer.parseInt(stepId);
        } catch (Exception ignore) {
            return null;
        }
    }

    private Integer inferNextStepNo(String stepId) {
        Integer current = parseStepNo(stepId);
        if (current == null) {
            return null;
        }
        return current + 1;
    }

    private void markSkillCompletedAndUnlock(Long userId, SkillNode completedSkill) {
        UserSkillProgress completed = userSkillProgressRepository.findByUserIdAndSkillId(userId, completedSkill.getId())
                .orElseGet(() -> UserSkillProgress.builder()
                        .userId(userId)
                        .skillId(completedSkill.getId())
                        .status("locked")
                        .build());
        completed.setStatus("completed");
        if (completed.getUnlockedAt() == null) {
            completed.setUnlockedAt(LocalDateTime.now());
        }
        if (completed.getCompletedAt() == null) {
            completed.setCompletedAt(LocalDateTime.now());
        }
        userSkillProgressRepository.save(completed);

        List<SkillDependency> dependencies = skillDependencyRepository.findAllByOrderBySkillIdAscIdAsc();
        Set<Long> unlockedTargets = dependencies.stream()
                .filter(dep -> Objects.equals(dep.getDependsOnSkillId(), completedSkill.getId()))
                .map(SkillDependency::getSkillId)
                .collect(java.util.stream.Collectors.toSet());

        if (unlockedTargets.isEmpty()) {
            return;
        }

        Map<Long, SkillNode> skillNodeById = skillNodeRepository.findAllById(unlockedTargets).stream()
                .collect(java.util.stream.Collectors.toMap(SkillNode::getId, java.util.function.Function.identity()));

        DeveloperAbility ability = abilityRepository.findByUserId(userId)
                .orElseGet(() -> DeveloperAbility.builder()
                        .userId(userId)
                        .coding(0)
                        .ai(0)
                        .systemDesign(0)
                        .theory(0)
                        .build());

        Map<String, Integer> abilityProfile = new LinkedHashMap<>();
        abilityProfile.put("coding", normalizeAbility(ability.getCoding()));
        abilityProfile.put("ai", normalizeAbility(ability.getAi()));
        abilityProfile.put("system", normalizeAbility(ability.getSystemDesign()));
        abilityProfile.put("system_design", normalizeAbility(ability.getSystemDesign()));
        abilityProfile.put("theory", normalizeAbility(ability.getTheory()));

        Map<Long, String> progressBySkillId = userSkillProgressRepository.findByUserId(userId).stream()
                .collect(java.util.stream.Collectors.toMap(UserSkillProgress::getSkillId, UserSkillProgress::getStatus, (a, b) -> b));

        for (Long skillId : unlockedTargets) {
            if ("completed".equals(progressBySkillId.get(skillId))) {
                continue;
            }

            boolean depsCompleted = dependencies.stream()
                    .filter(dep -> Objects.equals(dep.getSkillId(), skillId))
                    .allMatch(dep -> "completed".equals(progressBySkillId.get(dep.getDependsOnSkillId())));

            if (!depsCompleted) {
                continue;
            }

            SkillNode targetNode = skillNodeById.get(skillId);
            Map<String, Integer> unlockCondition = parseIntegerMap(targetNode == null ? null : targetNode.getUnlockConditionJson());
            boolean meetsAbility = unlockCondition.entrySet().stream()
                    .allMatch(entry -> abilityProfile.getOrDefault(entry.getKey().toLowerCase(Locale.ROOT), 0) >= entry.getValue());
            if (!meetsAbility) {
                continue;
            }

            UserSkillProgress unlocked = userSkillProgressRepository.findByUserIdAndSkillId(userId, skillId)
                    .orElseGet(() -> UserSkillProgress.builder()
                            .userId(userId)
                            .skillId(skillId)
                            .status("locked")
                            .build());
            unlocked.setStatus("unlocked");
            if (unlocked.getUnlockedAt() == null) {
                unlocked.setUnlockedAt(LocalDateTime.now());
            }
            userSkillProgressRepository.save(unlocked);
            progressBySkillId.put(skillId, "unlocked");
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

    private int applyAbilityGain(DeveloperAbility ability, String abilityName, int requestedGain) {
        if (requestedGain <= 0) {
            return 0;
        }

        switch (abilityName) {
            case "coding":
                return applyClampGain(ability.getCoding(), requestedGain, ability::setCoding);
            case "ai":
                return applyClampGain(ability.getAi(), requestedGain, ability::setAi);
            case "system":
            case "system_design":
                return applyClampGain(ability.getSystemDesign(), requestedGain, ability::setSystemDesign);
            case "theory":
                return applyClampGain(ability.getTheory(), requestedGain, ability::setTheory);
            default:
                throw new ResponseStatusException(BAD_REQUEST, "Unsupported reward ability: " + abilityName);
        }
    }

    private int applyClampGain(Integer beforeValue, int gain, java.util.function.IntConsumer setter) {
        int before = normalizeAbility(beforeValue);
        int after = Math.max(0, Math.min(100, before + gain));
        setter.accept(after);
        return after - before;
    }

    private int normalizeAbility(Integer value) {
        if (value == null) {
            return 0;
        }
        return Math.max(0, Math.min(100, value));
    }

    private String toJson(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }
}
