package com.nekova.backend.developer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class KnowledgeSessionCompleteRequest {

    @NotNull
    private Long userId;

    @NotBlank
    private String knowledgeId;

    @NotNull
    private Boolean completed;

    @NotNull
    private Integer score;

    @NotNull
    private Integer total;
}

