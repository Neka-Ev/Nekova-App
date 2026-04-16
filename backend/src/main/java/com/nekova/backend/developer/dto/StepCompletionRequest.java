package com.nekova.backend.developer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StepCompletionRequest {

    private Long userId;

    @NotBlank
    private String skillId;

    @NotBlank
    private String stepId;

    @NotNull
    private Boolean passed;

    // 1-based next step number to resume from on next entry.
    private Integer nextStepNo;

    // Mark session as completed when the frontend confirms current step is the final required step.
    private Boolean finalStep;

    // Optional runtime snapshot for restoring visual state.
    private String sessionStateJson;
}

