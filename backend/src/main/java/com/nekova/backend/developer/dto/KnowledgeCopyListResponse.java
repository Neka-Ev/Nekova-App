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
public class KnowledgeCopyListResponse {

    private Boolean ok;
    private Integer page;
    private Integer size;
    private Integer total;
    private List<KnowledgeCopyItem> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class KnowledgeCopyItem {
        private String copyId;
        private String skillId;
        private String name;
        private String status;
        private String stylePrompt;
        private Map<String, Integer> questionTypeCounts;
        private String referenceCopyId;
        private Boolean referenced;
        private String createdAt;
    }
}

