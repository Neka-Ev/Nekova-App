package com.nekova.backend.developer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class KnowledgeCopyRenameRequest {

    @NotNull
    private Long userId;

    @NotBlank
    private String name;
}

