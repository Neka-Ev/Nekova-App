package com.nekova.backend.developer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StepRewardRequest {

    private Long userId;

    @NotBlank
    private String skillId;

    @NotBlank
    private String stepId;

    @NotNull
    private RewardPayload reward;

    @Data
    public static class RewardPayload {
        @NotBlank
        private String ability;

        @NotNull
        private Integer xp;
    }
}

