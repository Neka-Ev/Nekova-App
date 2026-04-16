package com.nekova.backend.developer.service;

import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class DeveloperKnowledgeOrchestrationService {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    public GenerationStubPlan buildGeneratePlan(Long userId, String skillId, String stylePrompt, String referenceCopyId) {
        String traceId = "kgen_" + TS.format(LocalDateTime.now()) + "_" + UUID.randomUUID().toString().substring(0, 8);

        Map<String, Object> promptContext = new LinkedHashMap<>();
        promptContext.put("skillId", defaultString(skillId, ""));
        promptContext.put("stylePrompt", defaultString(stylePrompt, ""));
        promptContext.put("referenceCopyId", defaultString(referenceCopyId, ""));
        promptContext.put("userId", userId);

        String promptPreview = "[M3-STUB] Generate knowledge copy for skill="
                + defaultString(skillId, "")
                + ", style="
                + defaultString(stylePrompt, "")
                + ", reference="
                + defaultString(referenceCopyId, "");

        return new GenerationStubPlan(traceId, "/developer/knowledge/generate", promptPreview, promptContext);
    }

    private String defaultString(String raw, String fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        return raw;
    }

    public record GenerationStubPlan(
            String traceId,
            String pythonEndpoint,
            String promptPreview,
            Map<String, Object> promptContext
    ) {
    }
}

