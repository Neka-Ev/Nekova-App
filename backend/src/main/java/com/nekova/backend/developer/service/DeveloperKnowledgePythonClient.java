package com.nekova.backend.developer.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeveloperKnowledgePythonClient {

    private final RestTemplate restTemplate;

    @Value("${developer.python-service.enabled:true}")
    private boolean enabled;

    @Value("${developer.python-service.url:http://localhost:8001}")
    private String pythonServiceUrl;

    public Optional<Map<String, Object>> generateKnowledgeCopy(
            String traceId,
            Long userId,
            String skillId,
            String stylePrompt,
            Map<String, Object> referenceCopy,
            Map<String, Object> constraints,
            Map<String, Object> abilitySnapshot,
            String kbScope
    ) {
        if (!enabled) {
            return Optional.empty();
        }

        Map<String, Object> request = new LinkedHashMap<>();
        request.put("schemaVersion", "v1");
        request.put("traceId", traceId);
        request.put("userId", userId);
        request.put("skillId", skillId);
        request.put("stylePrompt", stylePrompt == null ? "" : stylePrompt);
        request.put("referenceCopy", referenceCopy == null ? Map.of() : referenceCopy);
        request.put("kbScope", kbScope == null ? "" : kbScope);
        request.put("abilitySnapshot", abilitySnapshot == null ? Map.of() : abilitySnapshot);
        request.put("constraints", constraints == null ? Map.of() : constraints);

        return postJson("/developer/knowledge/generate", request);
    }

    public Optional<Map<String, Object>> evaluateSubjective(
            String traceId,
            String question,
            String answer,
            Map<String, Object> rubric,
            java.util.List<Map<String, Object>> references
    ) {
        if (!enabled) {
            return Optional.empty();
        }

        Map<String, Object> request = new LinkedHashMap<>();
        request.put("schemaVersion", "v1");
        request.put("traceId", traceId);
        request.put("question", question == null ? "" : question);
        request.put("answer", answer == null ? "" : answer);
        request.put("rubric", rubric == null ? Map.of() : rubric);
        request.put("references", references == null ? java.util.Collections.emptyList() : references);

        return postJson("/developer/knowledge/evaluate-subjective", request);
    }

    public Optional<Map<String, Object>> evaluateCodeFill(
            String traceId,
            String question,
            String codeTemplate,
            List<String> answer,
            List<String> expected,
            Map<String, Object> rubric
    ) {
        if (!enabled) {
            return Optional.empty();
        }

        Map<String, Object> request = new LinkedHashMap<>();
        request.put("schemaVersion", "v1");
        request.put("traceId", traceId);
        request.put("question", question == null ? "" : question);
        request.put("codeTemplate", codeTemplate == null ? "" : codeTemplate);
        request.put("answer", answer == null ? java.util.Collections.emptyList() : answer);
        request.put("expected", expected == null ? java.util.Collections.emptyList() : expected);
        request.put("rubric", rubric == null ? Map.of() : rubric);

        return postJson("/developer/knowledge/evaluate-code-fill", request);
    }

    private Optional<Map<String, Object>> postJson(String path, Map<String, Object> payload) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            String url = pythonServiceUrl + path;
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(payload, headers);
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    url,
                    org.springframework.http.HttpMethod.POST,
                    entity,
                    new ParameterizedTypeReference<>() {}
            );
            Map<String, Object> body = response.getBody();
            if (body == null || !Boolean.TRUE.equals(body.get("ok"))) {
                log.warn("Developer python service returned non-ok body: path={}, body={}", path, body);
                return Optional.empty();
            }
            return Optional.of(body);
        } catch (RestClientException ex) {
            log.warn("Developer python service call failed: path={}, message={}", path, ex.getMessage());
            return Optional.empty();
        }
    }
}


