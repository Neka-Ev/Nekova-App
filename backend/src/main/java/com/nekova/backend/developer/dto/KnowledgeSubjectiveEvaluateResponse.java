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
public class KnowledgeSubjectiveEvaluateResponse {
    private Boolean ok;
    private Result result;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Result {
        private Boolean passed;
        private Double score;
        private String feedback;
        private List<String> suggestions;
        private List<Map<String, Object>> references;
    }
}

