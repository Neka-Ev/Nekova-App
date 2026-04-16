package com.nekova.backend.developer.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KnowledgeSessionDetailResponse {

    private Boolean ok;
    private String knowledgeId;
    private Long sessionId;
    private String status;
    private Integer currentQuestionNo;
    private Integer passedCount;
    private Integer totalCount;
    private Double score;
    private Integer requestedXp;
    private Integer actualXp;
    private Boolean rewardApplied;
    private String rewardReason;
    private Map<String, Integer> rewardAbilityGains;
    private List<AnswerItem> answers;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AnswerItem {
        private Integer questionId;
        private Boolean passed;
        private Double score;
        private Map<String, Object> answer;
        private String feedback;
        private List<String> suggestions;
        private String evaluatedAt;
    }
}

