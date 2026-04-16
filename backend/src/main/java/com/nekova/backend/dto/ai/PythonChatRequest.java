package com.nekova.backend.dto.ai;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class PythonChatRequest {
    private String query;
    private String agent_name;
    private List<HistoryItem> history;
    private String mode; // 模式："fast" 或 "expert"

    @Data
    @Builder
    public static class HistoryItem {
        private String role; // human, ai
        private String content;
    }
}

