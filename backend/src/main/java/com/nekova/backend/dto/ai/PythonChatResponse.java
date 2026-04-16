package com.nekova.backend.dto.ai;

import lombok.Data;

@Data
public class PythonChatResponse {
    private String response;
    // can add source_documents metadata if RAG sends it
}

