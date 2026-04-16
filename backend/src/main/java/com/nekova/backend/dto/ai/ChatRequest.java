package com.nekova.backend.dto.ai;

import lombok.Data;

@Data
public class ChatRequest {
    private Long userId;
    private Long conversationId; // If null, create new conversation
    private String message;
    private String mode; // 模式："fast" 或 "expert"
}

