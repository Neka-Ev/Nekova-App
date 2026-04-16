package com.nekova.backend.developer.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class KnowledgeCopyReferenceRequest {

    @NotNull
    private Long userId;

    private String note;

    // true: set as referenced, false: cancel reference
    private Boolean referenced;
}
