package com.nekova.backend.developer.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nekova.backend.developer.dto.*;
import com.nekova.backend.developer.entity.*;
import com.nekova.backend.developer.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeveloperKnowledgeService {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final int KNOWLEDGE_MAX_QUESTIONS = 20;
    private static final int KNOWLEDGE_MIN_QUESTIONS = 14;
    private static final double KNOWLEDGE_COMPLETION_PASS_RATIO = 0.70;
    private static final double SUBJECTIVE_PASS_THRESHOLD = 0.40;
    private static final int KNOWLEDGE_BASE_XP_PER_PASSED_QUESTION = 2;
    private static final int KNOWLEDGE_COMPLETION_BONUS_XP = 8;
    private static final int KNOWLEDGE_QUALITY_BONUS_XP = 4;
    private static final double KNOWLEDGE_QUALITY_SUBJECTIVE_THRESHOLD = 0.65;
    private static final int KNOWLEDGE_SESSION_XP_CAP = 40;
    private static final int KNOWLEDGE_DAILY_XP_CAP = 120;
    private static final double KNOWLEDGE_ABILITY_XP_CONVERSION_RATIO = 0.32;
    private static final int KNOWLEDGE_ABILITY_SESSION_CAP = 8;
    private static final Map<String, Integer> MIN_QUESTION_TYPE_COUNTS = Map.of(
            "choice", 5,
            "ordering", 5,
            "code_fill", 2,
            "subjective", 2
    );
    private static final Map<String, Integer> DEFAULT_QUESTION_TYPE_COUNTS = Map.of(
            "choice", 5,
            "ordering", 5,
            "code_fill", 5,
            "subjective", 5
    );

    private final ObjectMapper objectMapper;
    private final DeveloperIdentityService identityService;
    private final DeveloperDbInitializeService developerDbInitializeService;
    private final KnowledgePlaygroundRepository knowledgePlaygroundRepository;
    private final KnowledgeQuestionRepository knowledgeQuestionRepository;
    private final KnowledgeQuestionReferenceRepository knowledgeQuestionReferenceRepository;
    private final UserKnowledgeSessionRepository userKnowledgeSessionRepository;
    private final UserKnowledgeAnswerRepository userKnowledgeAnswerRepository;
    private final RewardLedgerRepository rewardLedgerRepository;
    private final XpLogRepository xpLogRepository;
    private final DeveloperProfileRepository profileRepository;
    private final DeveloperAbilityRepository abilityRepository;
    private final SkillNodeRepository skillNodeRepository;
    private final DeveloperKnowledgeOrchestrationService orchestrationService;
    private final DeveloperKnowledgePythonClient pythonClient;
    private final ConcurrentMap<String, Map<String, Object>> generationTaskStore = new ConcurrentHashMap<>();

    public KnowledgeSessionDetailResponse loadKnowledgeSessionDetail(Long userId, String knowledgeId) {
        identityService.requireDeveloper(userId);
        developerDbInitializeService.developer_db_initialize(userId);

        KnowledgePlayground playground = knowledgePlaygroundRepository
                .findByKnowledgeKeyAndIsActiveTrue(knowledgeId)
                .orElse(null);

        if (playground == null) {
            return KnowledgeSessionDetailResponse.builder()
                    .ok(true)
                    .knowledgeId(knowledgeId)
                    .status("not_started")
                    .answers(Collections.emptyList())
                    .build();
        }

        Optional<UserKnowledgeSession> latestSessionOpt = resolvePreferredSession(userId, playground.getId());

        if (latestSessionOpt.isEmpty()) {
            return KnowledgeSessionDetailResponse.builder()
                    .ok(true)
                    .knowledgeId(knowledgeId)
                    .status("not_started")
                    .answers(Collections.emptyList())
                    .build();
        }

        UserKnowledgeSession session = latestSessionOpt.get();
        Map<Long, Integer> questionNoByEntityId = knowledgeQuestionRepository.findByKnowledgeIdOrderByQuestionNoAsc(playground.getId())
                .stream()
                .collect(Collectors.toMap(KnowledgeQuestion::getId, KnowledgeQuestion::getQuestionNo, (a, b) -> b, LinkedHashMap::new));

        List<KnowledgeSessionDetailResponse.AnswerItem> answers = userKnowledgeAnswerRepository
                .findBySessionIdOrderByQuestionIdAsc(session.getId())
                .stream()
                .map(item -> KnowledgeSessionDetailResponse.AnswerItem.builder()
                        .questionId(questionNoByEntityId.getOrDefault(item.getQuestionId(), null))
                        .passed(item.getIsCorrect())
                        .score(item.getScore() == null ? null : item.getScore().doubleValue())
                        .answer(parseObjectMap(item.getAnswerJson()))
                        .feedback(defaultString(item.getFeedback(), ""))
                        .suggestions(parseStringList(item.getSuggestionsJson()))
                        .evaluatedAt(formatTime(item.getEvaluatedAt()))
                        .build())
                .toList();

        Map<String, Object> sessionState = parseObjectMap(session.getSessionStateJson());
        Map<String, Object> rewardState = parseObjectMap(toJson(sessionState.get("reward")));

        return KnowledgeSessionDetailResponse.builder()
                .ok(true)
                .knowledgeId(knowledgeId)
                .sessionId(session.getId())
                .status(defaultString(session.getStatus(), "not_started"))
                .currentQuestionNo(session.getCurrentQuestionNo())
                .passedCount(session.getPassedCount())
                .totalCount(session.getTotalCount())
                .score(session.getScore() == null ? 0D : session.getScore().doubleValue())
                .requestedXp(readInt(rewardState.get("requestedXp"), 0))
                .actualXp(readInt(rewardState.get("actualXp"), 0))
                .rewardApplied(Boolean.TRUE.equals(rewardState.get("rewardApplied")))
                .rewardReason(defaultString(readString(rewardState.get("rewardReason")), ""))
                .rewardAbilityGains(parseIntegerMap(rewardState.get("rewardAbilityGains")))
                .answers(answers)
                .build();
    }

    @Transactional
    public ApiAckResponse generateKnowledgeCopy(KnowledgeCopyGenerateRequest request) {
        identityService.requireDeveloper(request.getUserId());
        developerDbInitializeService.developer_db_initialize(request.getUserId());

        SkillNode skillNode = skillNodeRepository.findBySkillKey(request.getSkillId())
                .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "Unknown skillId: " + request.getSkillId()));

        DeveloperKnowledgeOrchestrationService.GenerationStubPlan plan = orchestrationService.buildGeneratePlan(
                request.getUserId(),
                request.getSkillId(),
                request.getStylePrompt(),
                request.getReferenceCopyId()
        );

        Map<String, Object> referenceCopy = loadReferenceCopyPayload(request.getUserId(), request.getReferenceCopyId());
        Map<String, Integer> questionTypeCounts = resolveQuestionTypeCounts(request.getQuestionTypeCounts());
        int configuredTotalQuestions = questionTypeCounts.values().stream().mapToInt(Integer::intValue).sum();
        String kbScope = buildKnowledgeKbScope(request.getSkillId());
        Map<String, Object> abilitySnapshot = buildAbilitySnapshot(request.getUserId());
        Map<String, Object> constraints = Map.of(
                "maxQuestions", KNOWLEDGE_MAX_QUESTIONS,
                "minQuestions", KNOWLEDGE_MIN_QUESTIONS,
                "totalQuestions", configuredTotalQuestions,
                "kbScope", kbScope,
                "questionTypeCounts", questionTypeCounts
        );
        Optional<Map<String, Object>> generationResult = pythonClient.generateKnowledgeCopy(
                plan.traceId(),
                request.getUserId(),
                request.getSkillId(),
                defaultString(request.getStylePrompt(), ""),
                referenceCopy,
                constraints,
                abilitySnapshot,
                kbScope
        );

        Map<String, Object> knowledgePayload = generationResult
                .map(body -> parseObjectMap(toJson(body.get("knowledge"))))
                .orElse(Collections.emptyMap());
        List<Map<String, Object>> generatedQuestions = parseQuestionPayloads(knowledgePayload.get("questions"));
        boolean hasGeneratedQuestions = !generatedQuestions.isEmpty();
        String orchestrationStatus = generationResult.isPresent() && hasGeneratedQuestions ? "python_live" : "fallback_stub";

        String copyId = "kcopy_" + request.getUserId() + "_" + System.currentTimeMillis();
        String fallbackTitle = skillNode.getName() + " 训练副本 " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMddHHmm"));
        String title = defaultString(request.getName(), defaultString(readString(knowledgePayload.get("title")), fallbackTitle));
        String description = defaultString(
                readString(knowledgePayload.get("description")),
                "Python agent unavailable, using fallback placeholder questions for now."
        );

        Map<String, Object> copyMeta = new LinkedHashMap<>();
        copyMeta.put("ownerUserId", request.getUserId());
        copyMeta.put("stylePrompt", defaultString(request.getStylePrompt(), ""));
        copyMeta.put("referenceCopyId", defaultString(request.getReferenceCopyId(), ""));
        copyMeta.put("referenced", false);
        copyMeta.put("traceId", plan.traceId());
        copyMeta.put("kbScope", kbScope);
        copyMeta.put("abilitySnapshot", abilitySnapshot);
        copyMeta.put("totalQuestions", configuredTotalQuestions);
        copyMeta.put("questionTypeCounts", questionTypeCounts);
        copyMeta.put("orchestration", Map.of(
                "status", orchestrationStatus,
                "pythonEndpoint", plan.pythonEndpoint(),
                "promptPreview", plan.promptPreview()
        ));
        copyMeta.put("createdAt", formatTime(LocalDateTime.now()));

        KnowledgePlayground copy = KnowledgePlayground.builder()
                .knowledgeKey(copyId)
                .skillId(skillNode.getId())
                .title(title)
                .description(description)
                .sourceType("copy")
                .sourceGeneratedBy("knowledge-copy-service")
                .sourceFilesJson("[]")
                .sourceDocumentsJson(toJson(Map.of("_copyMeta", copyMeta)))
                .isActive(true)
                .build();
        knowledgePlaygroundRepository.save(copy);

        if (!userKnowledgeSessionRepository.existsByUserIdAndKnowledgeId(request.getUserId(), copy.getId())) {
            UserKnowledgeSession initialSession = UserKnowledgeSession.builder()
                    .userId(request.getUserId())
                    .knowledgeId(copy.getId())
                    .status("not_started")
                    .currentQuestionNo(1)
                    .score(BigDecimal.ZERO)
                    .passedCount(0)
                    .totalCount(0)
                    .startedAt(LocalDateTime.now())
                    .lastInteractedAt(LocalDateTime.now())
                    .ruleVersion("v1")
                    .build();
            userKnowledgeSessionRepository.save(initialSession);
        }

        saveGeneratedQuestions(
                copy.getId(),
                hasGeneratedQuestions
                        ? generatedQuestions
                        : buildFallbackQuestions(skillNode.getSkillKey(), request.getStylePrompt(), questionTypeCounts)
        );

        return ApiAckResponse.builder()
                .ok(true)
                .message("Knowledge copy generated")
                .data(Map.of(
                        "copyId", copyId,
                        "traceId", plan.traceId(),
                        "orchestrationStatus", orchestrationStatus,
                        "skillId", request.getSkillId(),
                        "name", title,
                        "status", "not_started"
                ))
                .build();
    }

    public ApiAckResponse startGenerateKnowledgeCopyTask(KnowledgeCopyGenerateRequest request) {
        identityService.requireDeveloper(request.getUserId());
        developerDbInitializeService.developer_db_initialize(request.getUserId());

        String taskId = "kgen_" + request.getUserId() + "_" + System.currentTimeMillis();
        Map<String, Object> initial = new LinkedHashMap<>();
        initial.put("taskId", taskId);
        initial.put("status", "queued");
        initial.put("stage", "outline");
        initial.put("message", "queued");
        initial.put("updatedAt", formatTime(LocalDateTime.now()));
        generationTaskStore.put(taskId, initial);

        CompletableFuture.runAsync(() -> {
            try {
                updateTask(taskId, "running", "outline", "正在列出知识清单");
                Thread.sleep(200);
                updateTask(taskId, "running", "retrieve", "正在检索知识片段");
                Thread.sleep(200);
                updateTask(taskId, "running", "compose", "正在生成题目");

                ApiAckResponse response = generateKnowledgeCopy(request);

                updateTask(taskId, "running", "persist", "正在保存副本与题目");
                updateTask(taskId, "success", "completed", "副本生成完毕");
                Map<String, Object> taskData = generationTaskStore.getOrDefault(taskId, new LinkedHashMap<>());
                taskData.put("result", response.getData());
                taskData.put("ok", response.getOk());
                taskData.put("message", response.getMessage());
                generationTaskStore.put(taskId, taskData);
            } catch (Exception ex) {
                updateTask(taskId, "failed", "failed", "副本生成失败: " + ex.getMessage());
            }
        });

        return ApiAckResponse.builder()
                .ok(true)
                .message("Knowledge copy generation task started")
                .data(Map.of("taskId", taskId, "status", "queued"))
                .build();
    }

    public ApiAckResponse getGenerateKnowledgeCopyTaskStatus(Long userId, String taskId) {
        identityService.requireDeveloper(userId);
        developerDbInitializeService.developer_db_initialize(userId);
        Map<String, Object> status = generationTaskStore.get(taskId);
        if (status == null) {
            return ApiAckResponse.builder()
                    .ok(false)
                    .message("Task not found")
                    .data(Map.of("taskId", taskId, "status", "missing"))
                    .build();
        }
        return ApiAckResponse.builder()
                .ok(true)
                .message("Task status loaded")
                .data(status)
                .build();
    }

    public KnowledgeCopyListResponse listKnowledgeCopies(
            Long userId,
            String skillId,
            String name,
            String status,
            String style,
            String createdDate,
            Integer page,
            Integer size
    ) {
        identityService.requireDeveloper(userId);
        developerDbInitializeService.developer_db_initialize(userId);

        int safePage = page == null || page < 1 ? 1 : page;
        int safeSize = size == null || size < 1 ? 10 : Math.min(size, 100);

        Optional<Long> filterSkillNodeId = Optional.ofNullable(skillId)
                .filter(value -> !value.isBlank())
                .flatMap(value -> skillNodeRepository.findBySkillKey(value).map(SkillNode::getId));

        List<KnowledgePlayground> allCopies = knowledgePlaygroundRepository.findByIsActiveTrueOrderByIdDesc().stream()
                .filter(item -> "copy".equalsIgnoreCase(defaultString(item.getSourceType(), "")))
                .filter(item -> isCopyOwnedByUser(item, userId))
                .filter(item -> filterSkillNodeId.map(id -> Objects.equals(id, item.getSkillId())).orElse(true))
                .filter(item -> {
                    String keyword = defaultString(name, "").trim().toLowerCase(Locale.ROOT);
                    if (keyword.isBlank()) {
                        return true;
                    }
                    return defaultString(item.getTitle(), "").toLowerCase(Locale.ROOT).contains(keyword);
                })
                .toList();

        Map<Long, String> skillKeyById = skillNodeRepository.findByIsActiveTrueOrderByLevelRankAscIdAsc().stream()
                .collect(Collectors.toMap(SkillNode::getId, SkillNode::getSkillKey, (a, b) -> b));

        Map<Long, String> sessionStatusByKnowledgeId = new LinkedHashMap<>();
        if (!allCopies.isEmpty()) {
            List<Long> knowledgeIds = allCopies.stream().map(KnowledgePlayground::getId).toList();
            sessionStatusByKnowledgeId.putAll(userKnowledgeSessionRepository.findByUserIdAndKnowledgeIdInOrderByIdDesc(userId, knowledgeIds)
                    .stream()
                    .collect(Collectors.toMap(UserKnowledgeSession::getKnowledgeId, UserKnowledgeSession::getStatus, (a, b) -> a)));
        }

        List<KnowledgeCopyListResponse.KnowledgeCopyItem> filtered = allCopies.stream()
                .map(item -> toCopyListItem(item, sessionStatusByKnowledgeId.get(item.getId()), skillKeyById.get(item.getSkillId())))
                .filter(item -> {
                    String normalized = defaultString(status, "").trim().toLowerCase(Locale.ROOT);
                    return normalized.isBlank() || normalized.equals(item.getStatus());
                })
                .filter(item -> {
                    String styleKeyword = defaultString(style, "").trim().toLowerCase(Locale.ROOT);
                    if (styleKeyword.isBlank()) {
                        return true;
                    }
                    return defaultString(item.getStylePrompt(), "").toLowerCase(Locale.ROOT).contains(styleKeyword);
                })
                .filter(item -> {
                    String day = defaultString(createdDate, "").trim();
                    if (day.isBlank()) {
                        return true;
                    }
                    return defaultString(item.getCreatedAt(), "").startsWith(day);
                })
                .toList();

        int total = filtered.size();
        int start = Math.min((safePage - 1) * safeSize, total);
        int end = Math.min(start + safeSize, total);

        return KnowledgeCopyListResponse.builder()
                .ok(true)
                .page(safePage)
                .size(safeSize)
                .total(total)
                .items(filtered.subList(start, end))
                .build();
    }

    @Transactional
    public ApiAckResponse deleteKnowledgeCopy(Long userId, String copyId) {
        identityService.requireDeveloper(userId);
        developerDbInitializeService.developer_db_initialize(userId);

        KnowledgePlayground copy = knowledgePlaygroundRepository.findByKnowledgeKeyAndIsActiveTrue(copyId)
                .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "Copy not found: " + copyId));

        if (!"copy".equalsIgnoreCase(defaultString(copy.getSourceType(), ""))) {
            throw new ResponseStatusException(BAD_REQUEST, "Only generated copies can be deleted");
        }
        if (!isCopyOwnedByUser(copy, userId)) {
            throw new ResponseStatusException(BAD_REQUEST, "You do not own this copy");
        }

        cleanupKnowledgeCopyData(copy.getId());
        copy.setIsActive(false);
        knowledgePlaygroundRepository.save(copy);

        return ApiAckResponse.builder()
                .ok(true)
                .message("Knowledge copy deleted")
                .data(Map.of("copyId", copyId))
                .build();
    }

    @Transactional
    public ApiAckResponse batchDeleteKnowledgeCopies(Long userId, List<String> copyIds) {
        identityService.requireDeveloper(userId);
        developerDbInitializeService.developer_db_initialize(userId);

        List<String> deleted = new ArrayList<>();
        List<String> failed = new ArrayList<>();
        for (String copyId : Optional.ofNullable(copyIds).orElse(Collections.emptyList())) {
            try {
                deleteKnowledgeCopy(userId, copyId);
                deleted.add(copyId);
            } catch (Exception ex) {
                failed.add(copyId);
            }
        }

        return ApiAckResponse.builder()
                .ok(failed.isEmpty())
                .message(failed.isEmpty() ? "Batch delete success" : "Batch delete partial failure")
                .data(Map.of(
                        "deleted", deleted,
                        "failed", failed,
                        "deletedCount", deleted.size(),
                        "failedCount", failed.size()
                ))
                .build();
    }

    @Transactional
    public ApiAckResponse renameKnowledgeCopy(Long userId, String copyId, String name) {
        identityService.requireDeveloper(userId);
        developerDbInitializeService.developer_db_initialize(userId);

        KnowledgePlayground copy = knowledgePlaygroundRepository.findByKnowledgeKeyAndIsActiveTrue(copyId)
                .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "Copy not found: " + copyId));

        if (!"copy".equalsIgnoreCase(defaultString(copy.getSourceType(), ""))) {
            throw new ResponseStatusException(BAD_REQUEST, "Only generated copies can be renamed");
        }
        if (!isCopyOwnedByUser(copy, userId)) {
            throw new ResponseStatusException(BAD_REQUEST, "You do not own this copy");
        }

        copy.setTitle(defaultString(name, copy.getTitle()));
        knowledgePlaygroundRepository.save(copy);
        return ApiAckResponse.builder()
                .ok(true)
                .message("Knowledge copy renamed")
                .data(Map.of("copyId", copyId, "name", copy.getTitle()))
                .build();
    }

    @Transactional
    public ApiAckResponse referenceKnowledgeCopy(Long userId, String copyId, String note, Boolean referenced) {
        identityService.requireDeveloper(userId);
        developerDbInitializeService.developer_db_initialize(userId);

        KnowledgePlayground copy = knowledgePlaygroundRepository.findByKnowledgeKeyAndIsActiveTrue(copyId)
                .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "Copy not found: " + copyId));

        if (!"copy".equalsIgnoreCase(defaultString(copy.getSourceType(), ""))) {
            throw new ResponseStatusException(BAD_REQUEST, "Only generated copies can be referenced");
        }
        if (!isCopyOwnedByUser(copy, userId)) {
            throw new ResponseStatusException(BAD_REQUEST, "You do not own this copy");
        }

        boolean shouldReference = referenced == null || referenced;

        Map<String, Object> sourceDocs = parseObjectMap(copy.getSourceDocumentsJson());
        Map<String, Object> copyMeta = new LinkedHashMap<>();
        Object currentMeta = sourceDocs.get("_copyMeta");
        if (currentMeta instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                copyMeta.put(String.valueOf(entry.getKey()), entry.getValue());
            }
        }

        copyMeta.put("referenced", shouldReference);
        if (shouldReference) {
            copyMeta.put("referenceNote", defaultString(note, ""));
            copyMeta.put("referencedAt", formatTime(LocalDateTime.now()));
            copyMeta.put("referencedBy", userId);
        } else {
            copyMeta.remove("referenceNote");
            copyMeta.remove("referencedAt");
            copyMeta.remove("referencedBy");
        }
        sourceDocs.put("_copyMeta", copyMeta);

        copy.setSourceDocumentsJson(toJson(sourceDocs));
        knowledgePlaygroundRepository.save(copy);

        return ApiAckResponse.builder()
                .ok(true)
                .message(shouldReference ? "Knowledge copy referenced" : "Knowledge copy unreferenced")
                .data(Map.of("copyId", copyId, "referenced", shouldReference))
                .build();
    }

    public KnowledgeConfigResponse loadKnowledgeConfig(Long userId, String knowledgeId) {
        identityService.requireDeveloper(userId);
        developerDbInitializeService.developer_db_initialize(userId);

        KnowledgePlayground playground = knowledgePlaygroundRepository
                .findByKnowledgeKeyAndIsActiveTrue(knowledgeId)
                .orElse(null);

        if (playground == null) {
            return KnowledgeConfigResponse.builder()
                    .id(knowledgeId)
                    .title("知识训练副本（占位）")
                    .description("后端占位接口已就绪，等待知识题目数据入库。")
                    .source(KnowledgeConfigResponse.SourceInfo.builder()
                            .type("placeholder")
                            .generatedBy("backend-placeholder")
                            .files(Collections.emptyList())
                            .documents(Collections.emptyMap())
                            .build())
                    .questions(Collections.emptyList())
                    .build();
        }

        List<KnowledgeQuestion> questions = knowledgeQuestionRepository.findByKnowledgeIdOrderByQuestionNoAsc(playground.getId());
        List<Long> questionIds = questions.stream().map(KnowledgeQuestion::getId).toList();
        Map<Long, List<KnowledgeQuestionReference>> refMap = questionIds.isEmpty()
                ? Collections.emptyMap()
                : knowledgeQuestionReferenceRepository.findByQuestionIdInOrderByQuestionIdAscRefNoAsc(questionIds)
                .stream().collect(Collectors.groupingBy(KnowledgeQuestionReference::getQuestionId, LinkedHashMap::new, Collectors.toList()));

        List<KnowledgeConfigResponse.QuestionItem> questionItems = questions.stream()
                .map(question -> toQuestionItem(question, refMap.getOrDefault(question.getId(), Collections.emptyList())))
                .toList();

        return KnowledgeConfigResponse.builder()
                .id(playground.getKnowledgeKey())
                .title(playground.getTitle())
                .description(playground.getDescription())
                .source(KnowledgeConfigResponse.SourceInfo.builder()
                        .type(defaultString(playground.getSourceType(), "agent"))
                        .generatedBy(defaultString(playground.getSourceGeneratedBy(), "agent"))
                        .files(parseStringList(playground.getSourceFilesJson()))
                        .documents(parseObjectMap(playground.getSourceDocumentsJson()))
                        .build())
                .questions(questionItems)
                .build();
    }

    @Transactional
    public ApiAckResponse submitKnowledgeAnswer(KnowledgeAnswerRequest request) {
        identityService.requireDeveloper(request.getUserId());
        developerDbInitializeService.developer_db_initialize(request.getUserId());

        KnowledgePlayground playground = requireKnowledge(request.getKnowledgeId());
        KnowledgeQuestion question = knowledgeQuestionRepository
                .findByKnowledgeIdAndQuestionNo(playground.getId(), request.getQuestionId())
                .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "Question not found: " + request.getQuestionId()));

        Optional<UserKnowledgeSession> preferredSessionOpt = resolvePreferredSession(request.getUserId(), playground.getId());
        if (preferredSessionOpt.isPresent() && isTerminalSessionStatus(preferredSessionOpt.get().getStatus())) {
            return ApiAckResponse.builder()
                    .ok(false)
                    .message("Knowledge session already evaluated and locked")
                    .data(Map.of(
                            "knowledgeId", request.getKnowledgeId(),
                            "status", defaultString(preferredSessionOpt.get().getStatus(), "evaluated")
                    ))
                    .build();
        }

        UserKnowledgeSession session = preferredSessionOpt
                .orElseGet(() -> createNewSession(request.getUserId(), playground.getId()));

        session.setStatus("in_progress");
        session.setCurrentQuestionNo(request.getQuestionId());
        session.setLastInteractedAt(LocalDateTime.now());
        userKnowledgeSessionRepository.save(session);

        UserKnowledgeAnswer answer = userKnowledgeAnswerRepository
                .findBySessionIdAndQuestionId(session.getId(), question.getId())
                .orElseGet(() -> UserKnowledgeAnswer.builder()
                        .sessionId(session.getId())
                        .questionId(question.getId())
                        .build());

        Map<String, Object> answerPayload = request.getAnswer() == null ? Collections.emptyMap() : request.getAnswer();
        boolean evaluateNow = Boolean.TRUE.equals(request.getEvaluateNow());
        GradingResult grading = evaluateNow ? gradeAnswer(question, answerPayload, request.getUserId()) : null;
        Map<String, Object> evaluation = grading == null ? Collections.emptyMap() : grading.evaluationMeta();

        answer.setAnswerJson(toJson(answerPayload));
        answer.setIsCorrect(grading == null ? null : grading.passed());
        answer.setScore(grading == null ? null : BigDecimal.valueOf(grading.score()));
        answer.setFeedback(grading == null ? "" : readString(evaluation.get("feedback")));
        answer.setSuggestionsJson(grading == null ? "[]" : toJson(readStringList(evaluation.get("suggestions"))));
        answer.setEvaluationMetaJson(grading == null ? "{}" : toJson(evaluation));
        answer.setEvaluatedAt(grading == null ? null : LocalDateTime.now());
        userKnowledgeAnswerRepository.save(answer);

        log.info(
                "Knowledge answer persisted: userId={}, knowledgeId={}, sessionId={}, questionNo={}, evaluateNow={}, answerJson={}",
                request.getUserId(),
                request.getKnowledgeId(),
                session.getId(),
                request.getQuestionId(),
                evaluateNow,
                toJson(answerPayload)
        );

        List<UserKnowledgeAnswer> allAnswers = userKnowledgeAnswerRepository.findBySessionIdOrderByQuestionIdAsc(session.getId());
        int passedCount = (int) allAnswers.stream().filter(item -> Boolean.TRUE.equals(item.getIsCorrect())).count();
        int totalCount = knowledgeQuestionRepository.findByKnowledgeIdOrderByQuestionNoAsc(playground.getId()).size();

        Map<String, Object> sessionState = new LinkedHashMap<>();
        sessionState.put("lastQuestionNo", request.getQuestionId());
        sessionState.put("lastAnswer", answerPayload);
        sessionState.put("answeredCount", allAnswers.size());
        sessionState.put("passedCount", passedCount);

        session.setPassedCount(passedCount);
        session.setTotalCount(totalCount);
        session.setScore(BigDecimal.valueOf(passedCount));
        session.setSessionStateJson(toJson(sessionState));
        userKnowledgeSessionRepository.save(session);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("sessionId", session.getId());
        data.put("knowledgeId", request.getKnowledgeId());
        data.put("questionId", request.getQuestionId());
        data.put("questionType", normalizeQuestionType(question.getQuestionType()));
        data.put("evaluateNow", evaluateNow);
        data.put("passed", grading == null ? null : grading.passed());
        data.put("score", grading == null ? null : grading.score());
        data.put("feedback", grading == null ? "" : readString(evaluation.get("feedback")));
        data.put("suggestions", grading == null ? Collections.emptyList() : readStringList(evaluation.get("suggestions")));
        data.put("answeredCount", allAnswers.size());
        data.put("passedCount", passedCount);
        data.put("totalCount", totalCount);

        return ApiAckResponse.builder()
                .ok(true)
                .message(evaluateNow ? "Knowledge answer graded by backend" : "Knowledge answer saved by backend")
                .data(data)
                .build();
    }

    @Transactional
    public ApiAckResponse submitKnowledgeSession(KnowledgeSessionCompleteRequest request) {
        identityService.requireDeveloper(request.getUserId());
        developerDbInitializeService.developer_db_initialize(request.getUserId());

        KnowledgePlayground playground = requireKnowledge(request.getKnowledgeId());
        Optional<UserKnowledgeSession> preferredSessionOpt = resolvePreferredSession(request.getUserId(), playground.getId());
        if (preferredSessionOpt.isPresent() && isTerminalSessionStatus(preferredSessionOpt.get().getStatus())) {
            UserKnowledgeSession lockedSession = preferredSessionOpt.get();
            return ApiAckResponse.builder()
                    .ok(false)
                    .message("Knowledge session already submitted")
                    .data(Map.of(
                            "sessionId", lockedSession.getId(),
                            "status", defaultString(lockedSession.getStatus(), "evaluated"),
                            "completed", "completed".equalsIgnoreCase(defaultString(lockedSession.getStatus(), "")),
                            "score", lockedSession.getScore(),
                            "total", lockedSession.getTotalCount(),
                            "passedCount", lockedSession.getPassedCount(),
                            "evaluations", Collections.emptyList(),
                            "rewardApplied", false,
                            "rewardReason", "already_submitted"
                    ))
                    .build();
        }

        UserKnowledgeSession session = preferredSessionOpt
                .orElseGet(() -> createNewSession(request.getUserId(), playground.getId()));

        List<KnowledgeQuestion> questions = knowledgeQuestionRepository.findByKnowledgeIdOrderByQuestionNoAsc(playground.getId());
        List<UserKnowledgeAnswer> existingAnswers = userKnowledgeAnswerRepository.findBySessionIdOrderByQuestionIdAsc(session.getId());
        Map<Long, UserKnowledgeAnswer> answerByQuestionEntityId = existingAnswers.stream()
                .collect(Collectors.toMap(UserKnowledgeAnswer::getQuestionId, item -> item, (a, b) -> a, LinkedHashMap::new));

        int passedCount = 0;
        double subjectiveScoreTotal = 0D;
        int subjectiveCount = 0;
        List<Map<String, Object>> evaluations = new ArrayList<>();

        for (KnowledgeQuestion question : questions) {
            UserKnowledgeAnswer answer = answerByQuestionEntityId.get(question.getId());
            if (answer == null) {
                answer = UserKnowledgeAnswer.builder()
                        .sessionId(session.getId())
                        .questionId(question.getId())
                        .answerJson("{}")
                        .build();
            }

            Map<String, Object> answerPayload = parseObjectMap(answer.getAnswerJson());
            String questionType = normalizeQuestionType(question.getQuestionType());
            GradingResult grading = answerPayload.isEmpty()
                    ? buildUnansweredGradingResult(questionType)
                    : gradeAnswer(question, answerPayload, request.getUserId());

            Map<String, Object> evaluation = grading.evaluationMeta();
            answer.setIsCorrect(grading.passed());
            answer.setScore(BigDecimal.valueOf(grading.score()));
            answer.setFeedback(readString(evaluation.get("feedback")));
            answer.setSuggestionsJson(toJson(readStringList(evaluation.get("suggestions"))));
            answer.setEvaluationMetaJson(toJson(evaluation));
            answer.setEvaluatedAt(LocalDateTime.now());
            userKnowledgeAnswerRepository.save(answer);

            if (grading.passed()) {
                passedCount += 1;
            }

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("questionId", question.getQuestionNo());
            item.put("questionType", questionType);
            item.put("passed", grading.passed());
            item.put("score", grading.score());
            item.put("feedback", readString(evaluation.get("feedback")));
            item.put("suggestions", readStringList(evaluation.get("suggestions")));
            evaluations.add(item);

            if ("subjective".equals(questionType)) {
                subjectiveScoreTotal += Math.max(0D, grading.score());
                subjectiveCount += 1;
            }
        }

        int totalCount = questions.size();
        double passedRatio = totalCount <= 0 ? 0D : round2((double) passedCount / totalCount);
        double subjectiveAverage = subjectiveCount <= 0 ? 0D : round2(subjectiveScoreTotal / subjectiveCount);
        boolean completed = totalCount > 0 && passedRatio >= KNOWLEDGE_COMPLETION_PASS_RATIO;

        session.setStatus(completed ? "completed" : "evaluated");
        session.setScore(BigDecimal.valueOf(passedCount));
        session.setPassedCount(passedCount);
        session.setTotalCount(totalCount);
        session.setCurrentQuestionNo(Math.max(1, totalCount));
        session.setSubmittedAt(LocalDateTime.now());
        session.setEvaluatedAt(LocalDateTime.now());
        session.setLastInteractedAt(LocalDateTime.now());
        Map<String, Object> sessionState = new LinkedHashMap<>();
        sessionState.put("evaluatedAt", formatTime(LocalDateTime.now()));
        sessionState.put("answeredCount", existingAnswers.size());
        sessionState.put("passedCount", passedCount);
        sessionState.put("totalCount", totalCount);
        sessionState.put("passedRatio", passedRatio);
        sessionState.put("subjectiveAverage", subjectiveAverage);
        sessionState.put("completed", completed);
        session.setSessionStateJson(toJson(sessionState));
        userKnowledgeSessionRepository.save(session);

        Map<String, Object> rewardData = applyKnowledgeSessionReward(
                request.getUserId(),
                playground,
                session,
                completed,
                passedRatio,
                subjectiveAverage
        );

        sessionState.put("reward", buildRewardStateSnapshot(rewardData));
        session.setSessionStateJson(toJson(sessionState));
        userKnowledgeSessionRepository.save(session);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("sessionId", session.getId());
        data.put("status", session.getStatus());
        data.put("completed", completed);
        data.put("score", session.getScore());
        data.put("total", session.getTotalCount());
        data.put("passedCount", passedCount);
        data.put("passedRatio", passedRatio);
        data.put("subjectiveAverage", subjectiveAverage);
        data.put("evaluations", evaluations);
        data.putAll(rewardData);

        return ApiAckResponse.builder()
                .ok(true)
                .message("Knowledge session evaluated by backend")
                .data(data)
                .build();
    }

    private GradingResult buildUnansweredGradingResult(String questionType) {
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("score", 0D);
        meta.put("feedback", "该题未作答，评估记为未通过。");
        meta.put("suggestions", List.of("请先填写答案再提交评估"));
        meta.put("gradingSource", "backend_authoritative");
        meta.put("questionType", questionType);
        return new GradingResult(false, 0D, meta);
    }

    private Map<String, Object> applyKnowledgeSessionReward(
            Long userId,
            KnowledgePlayground playground,
            UserKnowledgeSession session,
            Boolean completed,
            double passedRatio,
            double subjectiveAverage
    ) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rewardApplied", false);

        int passedCount = Math.max(0, session.getPassedCount() == null ? 0 : session.getPassedCount());
        int totalCount = Math.max(1, session.getTotalCount() == null ? 1 : session.getTotalCount());
        int baseXp = Math.max(0, (int) Math.round(KNOWLEDGE_BASE_XP_PER_PASSED_QUESTION * passedCount));
        int completionBonus = Boolean.TRUE.equals(completed) ? KNOWLEDGE_COMPLETION_BONUS_XP : 0;
        int qualityBonus = subjectiveAverage >= KNOWLEDGE_QUALITY_SUBJECTIVE_THRESHOLD ? KNOWLEDGE_QUALITY_BONUS_XP : 0;
        int rawXp = Math.max(0, baseXp + completionBonus + qualityBonus);
        int sessionCappedXp = Math.min(rawXp, KNOWLEDGE_SESSION_XP_CAP);

        LocalDateTime dayStart = LocalDateTime.now().toLocalDate().atStartOfDay();
        LocalDateTime dayEnd = dayStart.plusDays(1);
        int todayEarned = Math.max(0, Optional.ofNullable(
                xpLogRepository.sumChangeAmountByUserIdAndSourceTypeAndCreatedAtBetween(
                        userId,
                        "knowledge_session",
                        dayStart,
                        dayEnd
                )
        ).orElse(0));

        int remainingDailyCap = Math.max(0, KNOWLEDGE_DAILY_XP_CAP - todayEarned);
        int requestedXp = Math.max(0, Math.min(sessionCappedXp, remainingDailyCap));

        result.put("baseXp", baseXp);
        result.put("completionBonusXp", completionBonus);
        result.put("qualityBonusXp", qualityBonus);
        result.put("rawXp", rawXp);
        result.put("sessionXpCap", KNOWLEDGE_SESSION_XP_CAP);
        result.put("dailyXpCap", KNOWLEDGE_DAILY_XP_CAP);
        result.put("todayEarned", todayEarned);
        result.put("requestedXp", requestedXp);
        result.put("passedRatio", passedRatio);
        result.put("subjectiveAverage", subjectiveAverage);

        if (requestedXp <= 0) {
            result.put("rewardReason", remainingDailyCap <= 0 ? "daily_cap_reached" : "no_reward_for_result");
            return result;
        }

        String idempotencyKey = String.format("knowledge_session:%d:%s:%d", userId, playground.getKnowledgeKey(), session.getId());
        result.put("idempotencyKey", idempotencyKey);
        if (rewardLedgerRepository.existsByIdempotencyKey(idempotencyKey)) {
            result.put("rewardReason", "already_applied");
            return result;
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

        String abilityKey = resolveKnowledgeRewardAbility(playground);
        Map<String, Integer> abilityGainMap = resolveKnowledgeAbilityGains(playground, requestedXp, ability);

        int actualGain = applyAbilityGainByMap(ability, abilityGainMap);
        abilityRepository.save(ability);

        int grantedXp = requestedXp;
        int totalXp = Math.max(0, profile.getTotalXp()) + grantedXp;
        int maxLevel = profile.getMaxLevel() == null || profile.getMaxLevel() < 1 ? 60 : profile.getMaxLevel();
        int level = Math.min((totalXp / 100) + 1, maxLevel);

        profile.setTotalXp(totalXp);
        profile.setCurrentLevelXp(totalXp % 100);
        profile.setNextLevelXp(level >= maxLevel ? 0 : level * 100);
        profile.setLevel(level);
        profileRepository.save(profile);

        Map<String, Object> rewardPayload = new LinkedHashMap<>();
        rewardPayload.put("ability", abilityKey);
        rewardPayload.put("abilityGains", abilityGainMap);
        rewardPayload.put("requestedXp", requestedXp);
        rewardPayload.put("actualXp", grantedXp);
        rewardPayload.put("abilityActualTotalGain", actualGain);
        rewardPayload.put("passedCount", passedCount);
        rewardPayload.put("totalCount", totalCount);
        rewardPayload.put("passedRatio", passedRatio);
        rewardPayload.put("subjectiveAverage", subjectiveAverage);
        rewardPayload.put("baseXp", baseXp);
        rewardPayload.put("completionBonusXp", completionBonus);
        rewardPayload.put("qualityBonusXp", qualityBonus);
        rewardPayload.put("rawXp", rawXp);
        rewardPayload.put("sessionXpCap", KNOWLEDGE_SESSION_XP_CAP);
        rewardPayload.put("dailyXpCap", KNOWLEDGE_DAILY_XP_CAP);
        rewardPayload.put("todayEarned", todayEarned);

        rewardLedgerRepository.save(RewardLedger.builder()
                .userId(userId)
                .sourceType("knowledge_session")
                .sourceId(playground.getKnowledgeKey() + ":" + session.getId())
                .rewardPayloadJson(toJson(rewardPayload))
                .idempotencyKey(idempotencyKey)
                .build());

        xpLogRepository.save(XpLog.builder()
                .userId(userId)
                .changeAmount(grantedXp)
                .reason("Knowledge session reward")
                .sourceType("knowledge_session")
                .sourceId(playground.getKnowledgeKey() + ":" + session.getId())
                .build());

        result.put("rewardApplied", true);
        result.put("rewardReason", "applied");
        result.put("rewardAbility", abilityKey);
        result.put("rewardAbilityGains", abilityGainMap);
        result.put("actualXp", grantedXp);
        result.put("abilityActualTotalGain", actualGain);
        result.put("level", profile.getLevel());
        result.put("totalXp", profile.getTotalXp());
        return result;
    }

    private Map<String, Object> buildRewardStateSnapshot(Map<String, Object> rewardData) {
        Map<String, Object> source = rewardData == null ? Collections.emptyMap() : rewardData;
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("rewardApplied", Boolean.TRUE.equals(source.get("rewardApplied")));
        snapshot.put("rewardReason", defaultString(readString(source.get("rewardReason")), ""));
        snapshot.put("requestedXp", readInt(source.get("requestedXp"), 0));
        snapshot.put("actualXp", readInt(source.get("actualXp"), 0));
        snapshot.put("rewardAbilityGains", parseIntegerMap(source.get("rewardAbilityGains")));
        return snapshot;
    }

    private String resolveKnowledgeRewardAbility(KnowledgePlayground playground) {
        if (playground == null || playground.getSkillId() == null) {
            return "theory";
        }

        return skillNodeRepository.findById(playground.getSkillId())
                .map(SkillNode::getAbilityWeightJson)
                .map(this::parseDoubleMap)
                .map(this::pickDominantAbility)
                .orElse("theory");
    }

    private String pickDominantAbility(Map<String, Double> weightMap) {
        if (weightMap == null || weightMap.isEmpty()) {
            return "theory";
        }

        return weightMap.entrySet().stream()
                .max(Comparator.comparingDouble(item -> item.getValue() == null ? 0D : item.getValue()))
                .map(Map.Entry::getKey)
                .map(this::normalizeAbilityKey)
                .orElse("theory");
    }

    private String normalizeAbilityKey(String raw) {
        String key = defaultString(raw, "theory").toLowerCase(Locale.ROOT);
        if ("system_design".equals(key)) {
            return "system";
        }
        if (!Set.of("coding", "ai", "system", "theory").contains(key)) {
            return "theory";
        }
        return key;
    }

    private int applyAbilityGain(DeveloperAbility ability, String abilityName, int requestedGain) {
        if (requestedGain <= 0) {
            return 0;
        }

        return switch (abilityName) {
            case "coding" -> applyClampGain(ability.getCoding(), requestedGain, ability::setCoding);
            case "ai" -> applyClampGain(ability.getAi(), requestedGain, ability::setAi);
            case "system" -> applyClampGain(ability.getSystemDesign(), requestedGain, ability::setSystemDesign);
            case "theory" -> applyClampGain(ability.getTheory(), requestedGain, ability::setTheory);
            default -> 0;
        };
    }

    private Map<String, Integer> resolveKnowledgeAbilityGains(KnowledgePlayground playground, int xp, DeveloperAbility ability) {
        if (xp <= 0) {
            return Map.of();
        }

        int abilityPointPool = Math.max(1, (int) Math.round(xp * KNOWLEDGE_ABILITY_XP_CONVERSION_RATIO));
        abilityPointPool = Math.min(abilityPointPool, KNOWLEDGE_ABILITY_SESSION_CAP);
        if (abilityPointPool <= 0) {
            return Map.of();
        }

        if (playground == null || playground.getSkillId() == null) {
            return Map.of("theory", attenuateAbilityGain("theory", abilityPointPool, ability));
        }

        Map<String, Double> weights = skillNodeRepository.findById(playground.getSkillId())
                .map(SkillNode::getAbilityWeightJson)
                .map(this::parseDoubleMap)
                .orElse(Collections.emptyMap());

        if (weights.isEmpty()) {
            return Map.of("theory", attenuateAbilityGain("theory", abilityPointPool, ability));
        }

        Map<String, Double> normalizedWeights = new LinkedHashMap<>();
        double sum = 0D;
        for (Map.Entry<String, Double> entry : weights.entrySet()) {
            String key = normalizeAbilityKey(entry.getKey());
            double value = Math.max(0D, entry.getValue() == null ? 0D : entry.getValue());
            normalizedWeights.put(key, normalizedWeights.getOrDefault(key, 0D) + value);
            sum += value;
        }

        if (sum <= 0D) {
            return Map.of("theory", attenuateAbilityGain("theory", abilityPointPool, ability));
        }

        Map<String, Integer> gains = new LinkedHashMap<>();
        int allocated = 0;
        String maxAbility = "theory";
        double maxWeight = -1D;

        for (Map.Entry<String, Double> entry : normalizedWeights.entrySet()) {
            String abilityType = entry.getKey();
            double weight = entry.getValue() / sum;
            int gain = (int) Math.floor(abilityPointPool * weight);
            gains.put(abilityType, gain);
            allocated += gain;
            if (weight > maxWeight) {
                maxWeight = weight;
                maxAbility = abilityType;
            }
        }

        int remain = Math.max(0, abilityPointPool - allocated);
        if (remain > 0) {
            gains.put(maxAbility, gains.getOrDefault(maxAbility, 0) + remain);
        }

        Map<String, Integer> attenuated = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : gains.entrySet()) {
            int value = attenuateAbilityGain(entry.getKey(), entry.getValue(), ability);
            if (value > 0) {
                attenuated.put(entry.getKey(), value);
            }
        }
        return attenuated;
    }

    private int attenuateAbilityGain(String abilityKey, int rawGain, DeveloperAbility ability) {
        if (rawGain <= 0 || ability == null) {
            return 0;
        }
        int current = switch (normalizeAbilityKey(abilityKey)) {
            case "coding" -> normalizeAbility(ability.getCoding());
            case "ai" -> normalizeAbility(ability.getAi());
            case "system" -> normalizeAbility(ability.getSystemDesign());
            case "theory" -> normalizeAbility(ability.getTheory());
            default -> 0;
        };

        double decay = Math.max(0.2, 1.0 - (current / 120.0));
        int scaled = (int) Math.floor(rawGain * decay);
        if (scaled <= 0 && current < 95) {
            return 1;
        }
        return Math.max(0, scaled);
    }

    private int applyAbilityGainByMap(DeveloperAbility ability, Map<String, Integer> gains) {
        int total = 0;
        for (Map.Entry<String, Integer> entry : gains.entrySet()) {
            int request = Math.max(0, entry.getValue() == null ? 0 : entry.getValue());
            if (request <= 0) {
                continue;
            }
            total += applyAbilityGain(ability, normalizeAbilityKey(entry.getKey()), request);
        }
        return total;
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

    public KnowledgeSubjectiveEvaluateResponse evaluateSubjective(KnowledgeSubjectiveEvaluateRequest request) {
        identityService.requireDeveloper(request.getUserId());
        developerDbInitializeService.developer_db_initialize(request.getUserId());

        KnowledgePlayground playground = requireKnowledge(request.getKnowledgeId());
        KnowledgeQuestion question = knowledgeQuestionRepository
                .findByKnowledgeIdAndQuestionNo(playground.getId(), request.getQuestionId())
                .orElse(null);

        Map<String, Object> rubric = request.getRubric();
        String questionText = "";
        if (question != null) {
            questionText = defaultString(question.getTitle(), "") + "\n" + defaultString(question.getDescription(), "");
            if ((rubric == null || rubric.isEmpty()) && question.getRubricJson() != null) {
                rubric = parseObjectMap(question.getRubricJson());
            }
        }
        Map<String, Object> finalRubric = rubric;

        Optional<Map<String, Object>> pythonResult = pythonClient.evaluateSubjective(
                "ksub_" + request.getUserId() + "_" + System.currentTimeMillis(),
                questionText,
                defaultString(request.getAnswer(), ""),
                rubric,
                request.getReferences()
        );

        GradingResult grading = pythonResult
                .map(this::toSubjectiveGradingResult)
                .orElseGet(() -> gradeSubjective(defaultString(request.getAnswer(), ""), finalRubric));

        List<String> suggestions = readStringList(grading.evaluationMeta().get("suggestions"));
        List<Map<String, Object>> references = parseQuestionPayloads(grading.evaluationMeta().get("references"));
        if (references.isEmpty() && request.getReferences() != null) {
            references = request.getReferences();
        }

        return KnowledgeSubjectiveEvaluateResponse.builder()
                .ok(true)
                .result(KnowledgeSubjectiveEvaluateResponse.Result.builder()
                        .passed(grading.passed())
                        .score(grading.score())
                        .feedback(readString(grading.evaluationMeta().get("feedback")))
                        .suggestions(suggestions)
                        .references(references)
                        .build())
                .build();
    }

    private Map<String, Object> loadReferenceCopyPayload(Long userId, String referenceCopyId) {
        if (referenceCopyId == null || referenceCopyId.isBlank()) {
            return Collections.emptyMap();
        }

        KnowledgePlayground copy = knowledgePlaygroundRepository.findByKnowledgeKeyAndIsActiveTrue(referenceCopyId)
                .orElse(null);
        if (copy == null || !isCopyOwnedByUser(copy, userId)) {
            return Collections.emptyMap();
        }

        List<KnowledgeQuestion> questions = knowledgeQuestionRepository.findByKnowledgeIdOrderByQuestionNoAsc(copy.getId());
        return Map.of(
                "copyId", referenceCopyId,
                "title", defaultString(copy.getTitle(), ""),
                "description", defaultString(copy.getDescription(), ""),
                "questions", questions.stream().map(this::toReferenceQuestion).toList()
        );
    }

    private Map<String, Object> toReferenceQuestion(KnowledgeQuestion question) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", question.getQuestionNo());
        result.put("type", normalizeQuestionType(question.getQuestionType()));
        result.put("title", defaultString(question.getTitle(), ""));
        result.put("description", defaultString(question.getDescription(), ""));
        result.put("options", parseStringList(question.getOptionsJson()));
        result.put("answerKey", parseJsonObject(question.getAnswerKeyJson()));
        result.put("code", defaultString(question.getCodeTemplate(), ""));
        result.put("language", defaultString(question.getCodeLanguage(), "text"));
        result.put("rubric", parseObjectMap(question.getRubricJson()));
        return result;
    }

    private List<Map<String, Object>> parseQuestionPayloads(Object value) {
        if (!(value instanceof List<?> rawList)) {
            return Collections.emptyList();
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Object item : rawList) {
            if (item instanceof Map<?, ?> map) {
                Map<String, Object> normalized = new LinkedHashMap<>();
                for (Map.Entry<?, ?> entry : map.entrySet()) {
                    normalized.put(String.valueOf(entry.getKey()), entry.getValue());
                }
                result.add(normalized);
            }
        }
        return result;
    }

    private List<Map<String, Object>> buildFallbackQuestions(String skillKey, String stylePrompt) {
        return buildFallbackQuestions(skillKey, stylePrompt, DEFAULT_QUESTION_TYPE_COUNTS);
    }

    private List<Map<String, Object>> buildFallbackQuestions(String skillKey, String stylePrompt, Map<String, Integer> questionTypeCounts) {
        List<Map<String, Object>> result = new ArrayList<>();
        String descriptionSuffix = (stylePrompt == null || stylePrompt.isBlank()) ? "" : " 风格提示: " + stylePrompt;

        int no = 1;
        for (String type : List.of("choice", "ordering", "code_fill", "subjective")) {
            int count = Math.max(0, questionTypeCounts.getOrDefault(type, 0));
            for (int i = 0; i < count; i++) {
                Map<String, Object> question = new LinkedHashMap<>();
                question.put("type", type);
                question.put("title", "Fallback 题目 " + no + "：" + defaultString(skillKey, "knowledge"));
                question.put("description", "当前 Python developer-agent 未响应，先用占位题保障前端流程可继续。" + descriptionSuffix);
                question.put("references", Collections.emptyList());

                if ("choice".equals(type)) {
                    question.put("options", List.of("先梳理需求约束", "直接跳过验证", "忽略报错"));
                    question.put("correct", "先梳理需求约束");
                } else if ("ordering".equals(type)) {
                    List<String> items = List.of("复现问题", "查看日志", "定位根因", "验证修复");
                    question.put("items", items);
                    question.put("correctOrder", items);
                } else if ("code_fill".equals(type)) {
                    question.put("language", "python");
                    question.put("code", "if response.status_code == ___:\n    data = response.json()");
                    question.put("answer", "200");
                } else {
                    question.put("rubricHint", "建议包含：复现步骤、证据定位、修复验证。");
                    question.put("rubric", Map.of(
                            "minLength", 60,
                            "requiredKeywords", List.of("复现", "日志", "验证")
                    ));
                }

                result.add(question);
                no += 1;
            }
        }

        return result;
    }

    private Map<String, Integer> resolveQuestionTypeCounts(Map<String, Integer> rawCounts) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put("choice", DEFAULT_QUESTION_TYPE_COUNTS.get("choice"));
        counts.put("ordering", DEFAULT_QUESTION_TYPE_COUNTS.get("ordering"));
        counts.put("code_fill", DEFAULT_QUESTION_TYPE_COUNTS.get("code_fill"));
        counts.put("subjective", DEFAULT_QUESTION_TYPE_COUNTS.get("subjective"));

        if (rawCounts != null && !rawCounts.isEmpty()) {
            for (String key : counts.keySet()) {
                if (rawCounts.containsKey(key) && rawCounts.get(key) != null) {
                    counts.put(key, Math.max(0, rawCounts.get(key)));
                }
            }
        }

        for (Map.Entry<String, Integer> minEntry : MIN_QUESTION_TYPE_COUNTS.entrySet()) {
            int actual = counts.getOrDefault(minEntry.getKey(), 0);
            if (actual < minEntry.getValue()) {
                throw new ResponseStatusException(
                        BAD_REQUEST,
                        "questionTypeCounts." + minEntry.getKey() + " must be >= " + minEntry.getValue()
                );
            }
        }

        int total = counts.values().stream().mapToInt(Integer::intValue).sum();
        if (total < KNOWLEDGE_MIN_QUESTIONS || total > KNOWLEDGE_MAX_QUESTIONS) {
            throw new ResponseStatusException(
                    BAD_REQUEST,
                    "questionTypeCounts total must be between " + KNOWLEDGE_MIN_QUESTIONS + " and " + KNOWLEDGE_MAX_QUESTIONS
            );
        }

        return counts;
    }

    @Transactional
    protected void saveGeneratedQuestions(Long knowledgeEntityId, List<Map<String, Object>> questionPayloads) {
        List<KnowledgeQuestion> oldQuestions = knowledgeQuestionRepository.findByKnowledgeIdOrderByQuestionNoAsc(knowledgeEntityId);
        if (!oldQuestions.isEmpty()) {
            knowledgeQuestionReferenceRepository.deleteByQuestionIdIn(oldQuestions.stream().map(KnowledgeQuestion::getId).toList());
            knowledgeQuestionRepository.deleteByKnowledgeId(knowledgeEntityId);
        }

        int no = 1;
        for (Map<String, Object> question : questionPayloads) {
            String type = normalizeQuestionType(readString(question.get("type")));
            List<String> options = readStringList(question.get("options"));
            if ("ordering".equals(type) && options.isEmpty()) {
                options = readStringList(question.get("items"));
            }

            KnowledgeQuestion entity = KnowledgeQuestion.builder()
                    .knowledgeId(knowledgeEntityId)
                    .questionNo(no)
                    .questionType(type)
                    .title(defaultString(readString(question.get("title")), "Untitled Question"))
                    .description(defaultString(readString(question.get("description")), ""))
                    .optionsJson(toJson(options))
                    .answerKeyJson(toJson(buildAnswerKey(type, question)))
                    .codeTemplate(defaultString(readString(question.get("code")), ""))
                    .codeLanguage(defaultString(readString(question.get("language")), "text"))
                    .rubricJson(toJson(parseObjectMap(toJson(question.get("rubric")))))
                    .rubricHint(defaultString(readString(question.get("rubricHint")), ""))
                    .build();
            knowledgeQuestionRepository.save(entity);

            List<Map<String, Object>> refs = parseQuestionPayloads(question.get("references"));
            int refNo = 1;
            for (Map<String, Object> ref : refs) {
                KnowledgeQuestionReference reference = KnowledgeQuestionReference.builder()
                        .questionId(entity.getId())
                        .refNo(refNo++)
                        .title(defaultString(readString(ref.get("title")), ""))
                        .filePath(defaultString(readString(ref.get("file")), ""))
                        .anchor(defaultString(readString(ref.get("anchor")), ""))
                        .lineStart(readInt(ref.get("lineStart"), 0))
                        .lineEnd(readInt(ref.get("lineEnd"), 0))
                        .snippet(defaultString(readString(ref.get("snippet")), ""))
                        .sourceUrl(defaultString(readString(ref.get("url")), ""))
                        .build();
                knowledgeQuestionReferenceRepository.save(reference);
            }
            no += 1;
        }
    }

    private Object buildAnswerKey(String type, Map<String, Object> question) {
        if ("ordering".equals(type)) {
            Map<String, Object> key = new LinkedHashMap<>();
            Object order = question.get("correctOrder") == null ? question.get("correct_order") : question.get("correctOrder");
            key.put("correctOrder", readStringList(order));
            return key;
        }
        if ("code_fill".equals(type)) {
            Map<String, Object> key = new LinkedHashMap<>();
            List<String> answers = readStringList(question.get("answers"));
            if (answers.isEmpty()) {
                String single = readString(question.get("answer"));
                if (single.isBlank()) {
                    single = readString(question.get("correct"));
                }
                if (!single.isBlank()) {
                    answers = List.of(single);
                }
            }
            String answer = answers.isEmpty() ? "" : answers.get(0);
            key.put("answers", answers);
            key.put("answer", answer);
            return key;
        }
        if ("subjective".equals(type)) {
            return Collections.emptyMap();
        }
        return readString(question.get("correct"));
    }

    private GradingResult toSubjectiveGradingResult(Map<String, Object> body) {
        Map<String, Object> result = parseObjectMap(toJson(body.get("result")));
        boolean passed = Boolean.TRUE.equals(result.get("passed"));
        double score = readDouble(result.get("score"), 0D);

        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("score", score);
        meta.put("feedback", defaultString(readString(result.get("feedback")), "主观题评估完成。"));
        meta.put("suggestions", readStringList(result.get("suggestions")));
        meta.put("references", parseQuestionPayloads(result.get("references")));
        meta.put("gradingSource", "python_agent");
        meta.put("questionType", "subjective");
        return new GradingResult(passed, score, meta);
    }

    private GradingResult gradeAnswer(KnowledgeQuestion question, Map<String, Object> answerPayload, Long userId) {
        String type = normalizeQuestionType(question.getQuestionType());
        if ("subjective".equals(type)) {
            return gradeSubjectiveByPython(question, answerPayload, userId);
        }
        return gradeObjective(question, type, answerPayload, userId);
    }

    private GradingResult gradeSubjectiveByPython(KnowledgeQuestion question, Map<String, Object> answerPayload, Long userId) {
        String answer = readString(answerPayload.get("subjectiveAnswer"));
        Map<String, Object> rubric = parseObjectMap(question.getRubricJson());
        List<Map<String, Object>> references = loadSubjectiveReferences(question.getId());
        String questionText = defaultString(question.getTitle(), "") + "\n" + defaultString(question.getDescription(), "");

        Optional<Map<String, Object>> pythonResult = pythonClient.evaluateSubjective(
                "ksub_eval_" + defaultString(String.valueOf(userId), "0") + "_" + question.getId() + "_" + System.currentTimeMillis(),
                questionText,
                answer,
                rubric,
                references
        );

        return pythonResult
                .map(this::toSubjectiveGradingResult)
                .orElseGet(() -> gradeSubjective(answer, rubric));
    }

    private List<Map<String, Object>> loadSubjectiveReferences(Long questionId) {
        if (questionId == null) {
            return Collections.emptyList();
        }

        return knowledgeQuestionReferenceRepository
                .findByQuestionIdInOrderByQuestionIdAscRefNoAsc(List.of(questionId))
                .stream()
                .map(ref -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("title", defaultString(ref.getTitle(), ""));
                    item.put("file", defaultString(ref.getFilePath(), ""));
                    item.put("anchor", defaultString(ref.getAnchor(), ""));
                    item.put("lineStart", ref.getLineStart());
                    item.put("lineEnd", ref.getLineEnd());
                    item.put("snippet", defaultString(ref.getSnippet(), ""));
                    item.put("url", defaultString(ref.getSourceUrl(), ""));
                    return item;
                })
                .toList();
    }

    private GradingResult gradeObjective(KnowledgeQuestion question, String questionType, Map<String, Object> answerPayload, Long userId) {
        Object answerKey = parseJsonObject(question.getAnswerKeyJson());
        boolean passed;
        String feedback;
        String gradingSource = "backend_authoritative";

        if ("ordering".equals(questionType)) {
            List<String> actual = readStringList(answerPayload.get("order"));
            List<String> expected = readCorrectOrder(answerKey);
            passed = Objects.equals(actual, expected);
            feedback = passed ? "排序正确，流程理解准确。" : "排序未通过，请检查执行顺序。";
        } else if ("code_fill".equals(questionType)) {
            GradingResult result = gradeCodeFillByPython(question, answerPayload, userId, answerKey);
            passed = result.passed();
            feedback = readString(result.evaluationMeta().get("feedback"));
            gradingSource = readString(result.evaluationMeta().get("gradingSource"));
        } else {
            String actual = readString(answerPayload.get("selected")).trim();
            String expected = readCorrectChoice(answerKey).trim();
            passed = expected.equals(actual);
            feedback = passed ? "选择正确。" : "选择未通过，请回看题干与选项。";
        }

        double score = passed ? 1.0 : 0.0;
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("score", score);
        meta.put("feedback", feedback);
        meta.put("suggestions", passed
                ? List.of("保持当前答题思路")
                : List.of("重新审题并定位关键条件", "结合提示逐项排查"));
        meta.put("gradingSource", gradingSource);
        meta.put("questionType", questionType);

        return new GradingResult(passed, score, meta);
    }

    private GradingResult gradeCodeFillByPython(
            KnowledgeQuestion question,
            Map<String, Object> answerPayload,
            Long userId,
            Object answerKey
    ) {
        List<String> actualAnswers = readCodeAnswers(answerPayload.get("input"));
        List<String> expectedAnswers = resolveExpectedCodeAnswers(question, answerKey);

        if (codeFillKeywordMatched(actualAnswers, expectedAnswers)) {
            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("score", 1D);
            meta.put("feedback", "代码补全通过（关键词匹配）。");
            meta.put("suggestions", List.of("保持当前答题思路"));
            meta.put("gradingSource", "backend_codefill_keyword_match");
            meta.put("questionType", "code_fill");
            return new GradingResult(true, 1D, meta);
        }

        Map<String, Object> rubric = parseObjectMap(question.getRubricJson());
        String questionText = defaultString(question.getTitle(), "") + "\n" + defaultString(question.getDescription(), "");

        Optional<Map<String, Object>> pythonResult = pythonClient.evaluateCodeFill(
                "kcode_eval_" + defaultString(String.valueOf(userId), "0") + "_" + question.getId() + "_" + System.currentTimeMillis(),
                questionText,
                defaultString(question.getCodeTemplate(), ""),
                actualAnswers,
                expectedAnswers,
                rubric
        );

        if (pythonResult.isPresent()) {
            Map<String, Object> result = parseObjectMap(toJson(pythonResult.get().get("result")));
            boolean passed = Boolean.TRUE.equals(result.get("passed"));
            double score = readDouble(result.get("score"), passed ? 1D : 0D);

            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("score", score);
            meta.put("feedback", defaultString(readString(result.get("feedback")), passed ? "代码补全通过。" : "代码补全未通过。"));
            meta.put("suggestions", readStringList(result.get("suggestions")));
            meta.put("gradingSource", defaultString(readString(result.get("gradingSource")), "python_codefill_llm"));
            meta.put("questionType", "code_fill");
            return new GradingResult(passed, score, meta);
        }

        boolean passed = Objects.equals(normalizeCodeAnswerList(actualAnswers), normalizeCodeAnswerList(expectedAnswers));
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("score", passed ? 1D : 0D);
        meta.put("feedback", passed ? "代码补全通过。" : "代码补全未通过，请检查语义和语法。" );
        meta.put("suggestions", passed ? List.of("保持当前答题思路") : List.of("核对每个占位符语义", "检查代码语法一致性"));
        meta.put("gradingSource", "backend_codefill_fallback");
        meta.put("questionType", "code_fill");
        return new GradingResult(passed, passed ? 1D : 0D, meta);
    }

    private boolean codeFillKeywordMatched(List<String> actualAnswers, List<String> expectedAnswers) {
        List<String> actual = normalizeCodeAnswerList(actualAnswers);
        List<String> expected = normalizeCodeAnswerList(expectedAnswers);
        if (actual.size() != expected.size()) {
            return false;
        }

        for (int i = 0; i < expected.size(); i++) {
            if (!singleBlankKeywordMatched(actual.get(i), expected.get(i))) {
                return false;
            }
        }
        return true;
    }

    private boolean singleBlankKeywordMatched(String actualRaw, String expectedRaw) {
        String actual = defaultString(actualRaw, "");
        String expected = defaultString(expectedRaw, "");
        if (actual.isBlank() || expected.isBlank()) {
            return false;
        }
        if (actual.equals(expected)) {
            return true;
        }

        List<String> tokens = extractCodeKeywords(expected);
        if (tokens.isEmpty()) {
            return actual.contains(expected) || expected.contains(actual);
        }

        for (String token : tokens) {
            if (!actual.contains(token)) {
                return false;
            }
        }
        return true;
    }

    private List<String> extractCodeKeywords(String source) {
        if (source == null || source.isBlank()) {
            return Collections.emptyList();
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("[a-zA-Z_][a-zA-Z0-9_]*|\\d+").matcher(source);
        List<String> result = new ArrayList<>();
        while (matcher.find()) {
            result.add(matcher.group().toLowerCase(Locale.ROOT));
        }
        return result;
    }

    private GradingResult gradeSubjective(String answerRaw, Map<String, Object> rubricInput) {
        String answer = defaultString(answerRaw, "").trim();
        Map<String, Object> rubric = rubricInput == null ? Collections.emptyMap() : rubricInput;
        int minLength = readInt(rubric.get("minLength"), 16);
        double lengthScore = Math.min(1.0, (double) answer.length() / Math.max(1, minLength));
        double score = round2(lengthScore);
        boolean passed = score >= SUBJECTIVE_PASS_THRESHOLD;

        String feedback = passed
                ? "回答覆盖了关键要点，可进入下一轮训练。"
                : "回答覆盖度不足，建议补充关键术语与完整流程。";

        List<String> suggestions = passed
                ? List.of("补充具体案例", "增加边界条件说明")
                : List.of("围绕评分关键词补齐答案", "按步骤描述问题分析与验证过程");

        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("score", score);
        meta.put("feedback", feedback);
        meta.put("suggestions", suggestions);
        meta.put("answerLength", answer.length());
        meta.put("minLength", minLength);
        meta.put("gradingSource", "backend_rule_based");
        meta.put("questionType", "subjective");

        return new GradingResult(passed, score, meta);
    }

    private String normalizeQuestionType(String typeRaw) {
        return defaultString(typeRaw, "choice").toLowerCase(Locale.ROOT);
    }

    private KnowledgeConfigResponse.QuestionItem toQuestionItem(
            KnowledgeQuestion question,
            List<KnowledgeQuestionReference> references
    ) {
        Object answerObj = parseJsonObject(question.getAnswerKeyJson());
        List<String> options = parseStringList(question.getOptionsJson());

        KnowledgeConfigResponse.QuestionItem.QuestionItemBuilder builder = KnowledgeConfigResponse.QuestionItem.builder()
                .id(question.getQuestionNo())
                .type(defaultString(question.getQuestionType(), "choice"))
                .title(defaultString(question.getTitle(), "Untitled"))
                .description(defaultString(question.getDescription(), ""))
                .references(references.stream().map(this::toReferenceItem).toList());

        String type = defaultString(question.getQuestionType(), "choice").toLowerCase(Locale.ROOT);
        if ("choice".equals(type)) {
            builder.options(options).correct(readCorrectChoice(answerObj));
        } else if ("ordering".equals(type)) {
            builder.items(options).correctOrder(readCorrectOrder(answerObj));
        } else if ("code_fill".equals(type)) {
            builder.code(defaultString(question.getCodeTemplate(), ""));
            builder.language(defaultString(question.getCodeLanguage(), "text"));
            builder.answer(readCodeAnswer(answerObj));
            builder.answers(resolveExpectedCodeAnswers(question, answerObj));
        } else if ("subjective".equals(type)) {
            builder.rubricHint(defaultString(question.getRubricHint(), ""));
            builder.rubric(parseObjectMap(question.getRubricJson()));
        }

        return builder.build();
    }

    private KnowledgeConfigResponse.ReferenceItem toReferenceItem(KnowledgeQuestionReference reference) {
        return KnowledgeConfigResponse.ReferenceItem.builder()
                .title(defaultString(reference.getTitle(), ""))
                .file(defaultString(reference.getFilePath(), ""))
                .anchor(defaultString(reference.getAnchor(), ""))
                .lineStart(reference.getLineStart())
                .lineEnd(reference.getLineEnd())
                .snippet(defaultString(reference.getSnippet(), ""))
                .url(defaultString(reference.getSourceUrl(), ""))
                .content("")
                .build();
    }

    private UserKnowledgeSession createNewSession(Long userId, Long knowledgeId) {
        UserKnowledgeSession session = UserKnowledgeSession.builder()
                .userId(userId)
                .knowledgeId(knowledgeId)
                .status("in_progress")
                .score(BigDecimal.ZERO)
                .passedCount(0)
                .totalCount(0)
                .startedAt(LocalDateTime.now())
                .lastInteractedAt(LocalDateTime.now())
                .ruleVersion("v1")
                .build();
        return userKnowledgeSessionRepository.save(session);
    }

    private void cleanupKnowledgeCopyData(Long knowledgeId) {
        List<UserKnowledgeSession> sessions = userKnowledgeSessionRepository.findByKnowledgeIdOrderByIdDesc(knowledgeId);
        List<Long> sessionIds = sessions.stream().map(UserKnowledgeSession::getId).toList();
        if (!sessionIds.isEmpty()) {
            userKnowledgeAnswerRepository.bulkDeleteBySessionIdIn(sessionIds);
        }

        List<KnowledgeQuestion> questions = knowledgeQuestionRepository.findByKnowledgeIdOrderByQuestionNoAsc(knowledgeId);
        List<Long> questionIds = questions.stream().map(KnowledgeQuestion::getId).toList();
        if (!questionIds.isEmpty()) {
            knowledgeQuestionReferenceRepository.deleteByQuestionIdIn(questionIds);
            knowledgeQuestionRepository.deleteByKnowledgeId(knowledgeId);
        }

        if (!sessionIds.isEmpty()) {
            userKnowledgeSessionRepository.deleteAllByIdInBatch(sessionIds);
        }
    }

    private void updateTask(String taskId, String status, String stage, String message) {
        Map<String, Object> taskData = generationTaskStore.getOrDefault(taskId, new LinkedHashMap<>());
        taskData.put("taskId", taskId);
        taskData.put("status", status);
        taskData.put("stage", stage);
        taskData.put("message", message);
        taskData.put("updatedAt", formatTime(LocalDateTime.now()));
        generationTaskStore.put(taskId, taskData);
    }

    private KnowledgePlayground requireKnowledge(String knowledgeId) {
        return knowledgePlaygroundRepository.findByKnowledgeKeyAndIsActiveTrue(knowledgeId)
                .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "Knowledge config not found: " + knowledgeId));
    }

    private KnowledgeCopyListResponse.KnowledgeCopyItem toCopyListItem(KnowledgePlayground item, String sessionStatusRaw, String skillKey) {
        String sessionStatus = normalizeSessionStatus(sessionStatusRaw);
        Map<String, Object> sourceDocs = parseObjectMap(item.getSourceDocumentsJson());
        Map<String, Object> copyMeta = sourceDocs.get("_copyMeta") instanceof Map<?, ?> map
                ? map.entrySet().stream().collect(Collectors.toMap(
                entry -> String.valueOf(entry.getKey()),
                Map.Entry::getValue,
                (a, b) -> b,
                LinkedHashMap::new
        ))
                : Collections.emptyMap();

        return KnowledgeCopyListResponse.KnowledgeCopyItem.builder()
                .copyId(item.getKnowledgeKey())
                .skillId(defaultString(skillKey, ""))
                .name(defaultString(item.getTitle(), ""))
                .status(sessionStatus)
                .stylePrompt(defaultString(readString(copyMeta.get("stylePrompt")), ""))
                .questionTypeCounts(parseIntegerMap(copyMeta.get("questionTypeCounts")))
                .referenceCopyId(defaultString(readString(copyMeta.get("referenceCopyId")), ""))
                .referenced(Boolean.TRUE.equals(copyMeta.get("referenced")))
                .createdAt(defaultString(readString(copyMeta.get("createdAt")), ""))
                .build();
    }

    private boolean isCopyOwnedByUser(KnowledgePlayground item, Long userId) {
        Map<String, Object> sourceDocs = parseObjectMap(item.getSourceDocumentsJson());
        Map<String, Object> copyMeta = extractCopyMeta(sourceDocs);
        long ownerId = readLong(copyMeta.get("ownerUserId"), -1L);
        return ownerId == userId;
    }

    private Map<String, Object> extractCopyMeta(Map<String, Object> sourceDocs) {
        Object rawMeta = sourceDocs.get("_copyMeta");
        if (!(rawMeta instanceof Map<?, ?> map)) {
            return Collections.emptyMap();
        }
        Map<String, Object> copyMeta = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            copyMeta.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        return copyMeta;
    }

    private String normalizeSessionStatus(String raw) {
        String value = defaultString(raw, "").toLowerCase(Locale.ROOT);
        return switch (value) {
            case "in_progress" -> "in_progress";
            case "evaluated", "completed" -> "completed";
            default -> "not_started";
        };
    }

    private String readCorrectChoice(Object answerObj) {
        if (answerObj instanceof String str) {
            return str;
        }
        if (answerObj instanceof Map<?, ?> map) {
            return readString(map.get("correct"));
        }
        return "";
    }

    private List<String> readCorrectOrder(Object answerObj) {
        if (answerObj instanceof List<?> list) {
            return list.stream().map(item -> String.valueOf(item)).toList();
        }
        if (answerObj instanceof Map<?, ?> map) {
            Object value = map.get("correct_order");
            if (value == null) {
                value = map.get("correctOrder");
            }
            return readStringList(value);
        }
        return Collections.emptyList();
    }

    private String readCodeAnswer(Object answerObj) {
        List<String> answers = readCodeAnswers(answerObj);
        if (!answers.isEmpty()) {
            return answers.get(0);
        }

        if (answerObj instanceof String str) {
            return str;
        }
        if (answerObj instanceof Map<?, ?> map) {
            Object value = map.get("answer");
            if (value == null) {
                value = map.get("correct");
            }
            return readString(value);
        }
        return "";
    }

    private List<String> readCodeAnswers(Object value) {
        if (value instanceof Map<?, ?> map) {
            Object answers = map.get("answers");
            if (answers == null) {
                answers = map.get("answerList");
            }
            List<String> answerList = readStringList(answers).stream()
                    .map(item -> item == null ? "" : item.trim())
                    .toList();
            if (!answerList.isEmpty()) {
                return answerList;
            }

            Object single = map.get("answer");
            if (single == null) {
                single = map.get("correct");
            }
            String item = readString(single).trim();
            return item.isBlank() ? Collections.emptyList() : List.of(item);
        }

        if (value instanceof List<?> list) {
            return list.stream().map(item -> String.valueOf(item == null ? "" : item).trim()).toList();
        }

        String single = readString(value).trim();
        if (single.isBlank()) {
            return Collections.emptyList();
        }
        return List.of(single);
    }

    private List<String> resolveExpectedCodeAnswers(KnowledgeQuestion question, Object answerObj) {
        List<String> answers = readCodeAnswers(answerObj);
        int blankCount = countCodeBlankSlots(question == null ? null : question.getCodeTemplate());
        if (blankCount <= 1 || answers.size() != 1) {
            return answers;
        }

        String packed = answers.get(0);
        List<String> splitAnswers = splitPackedAnswers(packed);
        if (!splitAnswers.isEmpty()) {
            return splitAnswers;
        }
        return answers;
    }

    private List<String> normalizeCodeAnswerList(List<String> input) {
        return Optional.ofNullable(input).orElse(Collections.emptyList()).stream()
                .map(item -> defaultString(item, ""))
                .map(item -> item.replaceAll("\\s+", ""))
                .map(item -> item.toLowerCase(Locale.ROOT))
                .toList();
    }

    private int countCodeBlankSlots(String codeTemplate) {
        if (codeTemplate == null || codeTemplate.isBlank()) {
            return 0;
        }
        int count = 0;
        int start = 0;
        while (true) {
            int index = codeTemplate.indexOf("___", start);
            if (index < 0) {
                break;
            }
            count += 1;
            start = index + 3;
        }
        return count;
    }

    private List<String> splitPackedAnswers(String packed) {
        String source = defaultString(packed, "").trim();
        if (source.isBlank()) {
            return Collections.emptyList();
        }

        String trimmed = source;
        if ((trimmed.startsWith("[") && trimmed.endsWith("]")) || (trimmed.startsWith("(") && trimmed.endsWith(")"))) {
            trimmed = trimmed.substring(1, trimmed.length() - 1).trim();
        }

        String[] delimiters = new String[]{"||", "|", ";", ","};
        for (String delimiter : delimiters) {
            if (!trimmed.contains(delimiter)) {
                continue;
            }
            List<String> parts = Stream.of(trimmed.split(java.util.regex.Pattern.quote(delimiter)))
                    .map(String::trim)
                    .map(part -> part.replaceAll("^['\"`]+|['\"`]+$", ""))
                    .filter(part -> !part.isBlank())
                    .toList();
            if (parts.size() > 1) {
                return parts;
            }
        }
        return Collections.emptyList();
    }

    private Optional<UserKnowledgeSession> resolvePreferredSession(Long userId, Long knowledgeEntityId) {
        List<UserKnowledgeSession> sessions = userKnowledgeSessionRepository.findByUserIdAndKnowledgeIdOrderByIdDesc(userId, knowledgeEntityId);
        if (sessions.isEmpty()) {
            return Optional.empty();
        }

        return sessions.stream()
                .filter(item -> isTerminalSessionStatus(item.getStatus()))
                .findFirst()
                .or(() -> Optional.of(sessions.get(0)));
    }

    private boolean isTerminalSessionStatus(String statusRaw) {
        String status = defaultString(statusRaw, "").toLowerCase(Locale.ROOT);
        return "evaluated".equals(status) || "completed".equals(status) || "submitted".equals(status);
    }

    private Map<String, Object> parseObjectMap(String raw) {
        if (raw == null || raw.isBlank()) {
            return Collections.emptyMap();
        }
        try {
            return objectMapper.readValue(raw, new TypeReference<Map<String, Object>>() {});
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

    private Map<String, Object> buildAbilitySnapshot(Long userId) {
        DeveloperAbility ability = abilityRepository.findByUserId(userId)
                .orElseGet(() -> DeveloperAbility.builder()
                        .userId(userId)
                        .coding(0)
                        .ai(0)
                        .systemDesign(0)
                        .theory(0)
                        .build());

        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("coding", normalizeAbility(ability.getCoding()));
        snapshot.put("ai", normalizeAbility(ability.getAi()));
        snapshot.put("systemDesign", normalizeAbility(ability.getSystemDesign()));
        snapshot.put("theory", normalizeAbility(ability.getTheory()));
        return snapshot;
    }

    private String buildKnowledgeKbScope(String skillId) {
        String normalized = defaultString(skillId, "general").trim().toLowerCase(Locale.ROOT);
        normalized = normalized.replaceAll("[^a-z0-9_\\-]", "_");
        normalized = normalized.replaceAll("_+", "_");
        if (normalized.isBlank()) {
            normalized = "general";
        }
        if (!normalized.startsWith("knowledge_")) {
            normalized = "knowledge_" + normalized;
        }
        return normalized;
    }

    private Object parseJsonObject(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(raw, Object.class);
        } catch (Exception ignore) {
            return null;
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }

    private String readString(Object value) {
        if (value == null) {
            return "";
        }
        return String.valueOf(value);
    }

    private List<String> readStringList(Object value) {
        if (value instanceof List<?> list) {
            return list.stream().map(String::valueOf).toList();
        }
        return Collections.emptyList();
    }

    private Map<String, Integer> parseIntegerMap(Object raw) {
        if (!(raw instanceof Map<?, ?> map)) {
            return Collections.emptyMap();
        }
        Map<String, Integer> result = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            String key = String.valueOf(entry.getKey());
            try {
                result.put(key, Integer.parseInt(String.valueOf(entry.getValue())));
            } catch (Exception ignore) {
                result.put(key, 0);
            }
        }
        return result;
    }

    private int readInt(Object value, int defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (Exception ignore) {
            return defaultValue;
        }
    }

    private double readDouble(Object value, double defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (Exception ignore) {
            return defaultValue;
        }
    }

    private long readLong(Object value, long defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (Exception ignore) {
            return defaultValue;
        }
    }

    private String defaultString(String value, String defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return value;
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private String formatTime(LocalDateTime time) {
        if (time == null) {
            return null;
        }
        return time.format(TIME_FORMATTER);
    }

    private record GradingResult(boolean passed, double score, Map<String, Object> evaluationMeta) {
    }
}

