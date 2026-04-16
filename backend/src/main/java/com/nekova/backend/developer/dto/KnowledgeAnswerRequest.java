package com.nekova.backend.developer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

@Data
public class KnowledgeAnswerRequest {

    @NotNull
    private Long userId;

    @NotBlank
    private String knowledgeId;

    @NotNull
    private Integer questionId;

    // Kept for backward compatibility; backend authoritative grading no longer trusts this value.
    private Boolean passed;

    private Map<String, Object> answer;

    private Map<String, Object> evaluation;

    // false: only persist answer; true: persist + grade immediately.
    private Boolean evaluateNow;
}

