package com.nekova.backend.developer.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class KnowledgeCopyBatchDeleteRequest {

    @NotNull
    private Long userId;

    private List<String> copyIds;
}

