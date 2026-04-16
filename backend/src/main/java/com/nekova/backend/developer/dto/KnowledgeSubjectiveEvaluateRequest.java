package com.nekova.backend.developer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class KnowledgeSubjectiveEvaluateRequest {

    @NotNull
    private Long userId;

    @NotBlank
    private String knowledgeId;

    @NotNull
    private Integer questionId;

    private String answer;

    private Map<String, Object> rubric;

    private List<Map<String, Object>> references;
}

