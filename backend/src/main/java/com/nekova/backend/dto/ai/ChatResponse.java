package com.nekova.backend.dto.ai;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ChatResponse {
    private Long conversationId;
    private String response;
    private String agentName;
}

