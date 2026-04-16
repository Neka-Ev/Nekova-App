package com.nekova.backend.developer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

@Data
public class KnowledgeCopyGenerateRequest {

    @NotNull
    private Long userId;

    @NotBlank
    private String skillId;

    private String stylePrompt;

    private String referenceCopyId;

    private String name;

    private Map<String, Integer> questionTypeCounts;
}

