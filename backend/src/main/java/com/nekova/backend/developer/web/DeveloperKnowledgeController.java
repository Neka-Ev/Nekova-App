package com.nekova.backend.developer.web;

import com.nekova.backend.developer.dto.*;
import com.nekova.backend.developer.service.DeveloperKnowledgeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class DeveloperKnowledgeController {

    private final DeveloperKnowledgeService developerKnowledgeService;

    @GetMapping({"/api/knowledge/{knowledgeId}", "/api/developer/knowledge/{knowledgeId}"})
    public ResponseEntity<KnowledgeConfigResponse> getKnowledgeConfig(
            @PathVariable String knowledgeId,
            @RequestParam Long userId
    ) {
        return ResponseEntity.ok(developerKnowledgeService.loadKnowledgeConfig(userId, knowledgeId));
    }

    @GetMapping({"/api/knowledge/{knowledgeId}/session", "/api/developer/knowledge/{knowledgeId}/session"})
    public ResponseEntity<KnowledgeSessionDetailResponse> getKnowledgeSessionDetail(
            @PathVariable String knowledgeId,
            @RequestParam Long userId
    ) {
        return ResponseEntity.ok(developerKnowledgeService.loadKnowledgeSessionDetail(userId, knowledgeId));
    }

    @PostMapping({"/api/knowledge/answer", "/api/developer/knowledge/answer"})
    public ResponseEntity<ApiAckResponse> submitKnowledgeAnswer(@RequestBody @Valid KnowledgeAnswerRequest request) {
        return ResponseEntity.ok(developerKnowledgeService.submitKnowledgeAnswer(request));
    }

    @PostMapping({"/api/knowledge/session-complete", "/api/developer/knowledge/session-complete"})
    public ResponseEntity<ApiAckResponse> submitKnowledgeSession(@RequestBody @Valid KnowledgeSessionCompleteRequest request) {
        return ResponseEntity.ok(developerKnowledgeService.submitKnowledgeSession(request));
    }

    @PostMapping({"/api/knowledge/subjective-evaluate", "/api/developer/knowledge/subjective-evaluate"})
    public ResponseEntity<KnowledgeSubjectiveEvaluateResponse> evaluateSubjective(
            @RequestBody @Valid KnowledgeSubjectiveEvaluateRequest request
    ) {
        return ResponseEntity.ok(developerKnowledgeService.evaluateSubjective(request));
    }

    @PostMapping({"/api/knowledge/copies/generate", "/api/developer/knowledge/copies/generate"})
    public ResponseEntity<ApiAckResponse> generateKnowledgeCopy(@RequestBody @Valid KnowledgeCopyGenerateRequest request) {
        return ResponseEntity.ok(developerKnowledgeService.generateKnowledgeCopy(request));
    }

    @PostMapping({"/api/knowledge/copies/generate/start", "/api/developer/knowledge/copies/generate/start"})
    public ResponseEntity<ApiAckResponse> startGenerateKnowledgeCopy(@RequestBody @Valid KnowledgeCopyGenerateRequest request) {
        return ResponseEntity.ok(developerKnowledgeService.startGenerateKnowledgeCopyTask(request));
    }

    @GetMapping({"/api/knowledge/copies/generate/tasks/{taskId}", "/api/developer/knowledge/copies/generate/tasks/{taskId}"})
    public ResponseEntity<ApiAckResponse> getGenerateKnowledgeCopyTaskStatus(
            @PathVariable String taskId,
            @RequestParam Long userId
    ) {
        return ResponseEntity.ok(developerKnowledgeService.getGenerateKnowledgeCopyTaskStatus(userId, taskId));
    }

    @GetMapping({"/api/knowledge/copies", "/api/developer/knowledge/copies"})
    public ResponseEntity<KnowledgeCopyListResponse> listKnowledgeCopies(
            @RequestParam Long userId,
            @RequestParam(required = false) String skillId,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String style,
            @RequestParam(required = false) String createdDate,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size
    ) {
        return ResponseEntity.ok(developerKnowledgeService.listKnowledgeCopies(userId, skillId, name, status, style, createdDate, page, size));
    }

    @DeleteMapping({"/api/knowledge/copies/{copyId}", "/api/developer/knowledge/copies/{copyId}"})
    public ResponseEntity<ApiAckResponse> deleteKnowledgeCopy(
            @PathVariable String copyId,
            @RequestParam Long userId
    ) {
        return ResponseEntity.ok(developerKnowledgeService.deleteKnowledgeCopy(userId, copyId));
    }

    @PostMapping({"/api/knowledge/copies/batch-delete", "/api/developer/knowledge/copies/batch-delete"})
    public ResponseEntity<ApiAckResponse> batchDeleteKnowledgeCopy(@RequestBody @Valid KnowledgeCopyBatchDeleteRequest request) {
        return ResponseEntity.ok(developerKnowledgeService.batchDeleteKnowledgeCopies(request.getUserId(), request.getCopyIds()));
    }

    @PostMapping({"/api/knowledge/copies/{copyId}/rename", "/api/developer/knowledge/copies/{copyId}/rename"})
    public ResponseEntity<ApiAckResponse> renameKnowledgeCopy(
            @PathVariable String copyId,
            @RequestBody @Valid KnowledgeCopyRenameRequest request
    ) {
        return ResponseEntity.ok(developerKnowledgeService.renameKnowledgeCopy(request.getUserId(), copyId, request.getName()));
    }

    @PostMapping({"/api/knowledge/copies/{copyId}/reference", "/api/developer/knowledge/copies/{copyId}/reference"})
    public ResponseEntity<ApiAckResponse> referenceKnowledgeCopy(
            @PathVariable String copyId,
            @RequestBody @Valid KnowledgeCopyReferenceRequest request
    ) {
        return ResponseEntity.ok(developerKnowledgeService.referenceKnowledgeCopy(
                request.getUserId(),
                copyId,
                request.getNote(),
                request.getReferenced()
        ));
    }
}
