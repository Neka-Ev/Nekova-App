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
public class KnowledgeConfigResponse {

    private String id;
    private String title;
    private String description;
    private SourceInfo source;
    private List<QuestionItem> questions;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SourceInfo {
        private String type;
        private String generatedBy;
        private List<String> files;
        private Map<String, Object> documents;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class QuestionItem {
        private Integer id;
        private String type;
        private String title;
        private String description;
        private List<String> options;
        private String correct;
        private List<String> items;
        private List<String> correctOrder;
        private String code;
        private String language;
        private String answer;
        private List<String> answers;
        private String rubricHint;
        private Map<String, Object> rubric;
        private List<ReferenceItem> references;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReferenceItem {
        private String title;
        private String file;
        private String anchor;
        private Integer lineStart;
        private Integer lineEnd;
        private String snippet;
        private String url;
        private String content;
    }
}

