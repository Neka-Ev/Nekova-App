package com.nekova.backend.service;

import com.nekova.backend.dto.ai.*;
import com.nekova.backend.entity.*;
import com.nekova.backend.repository.AiConversationRepository;
import com.nekova.backend.repository.AiMessageRepository;
import com.nekova.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;


import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiService {

    private final AiConversationRepository conversationRepository;
    private final AiMessageRepository messageRepository;
    private final UserRepository userRepository;
    private final RestTemplate restTemplate;

    @Value("${ai.python-service.url:http://localhost:8000}")
    private String pythonServiceUrl;

    public ChatResponse chat(ChatRequest request) {
        // 1. Validate User
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        // 2. Get or Create Conversation
        AiConversation conversation = null;
        if (request.getConversationId() != null) {
            conversation = conversationRepository.findById(request.getConversationId())
                    .orElseThrow(() -> new RuntimeException("Conversation not found"));
            // Permission check: ensure user owns the conversation
            if (!conversation.getUser().getId().equals(user.getId())) {
                throw new RuntimeException("Wait a sec, this is not your conversation!");
            }
        } else {
            conversation = AiConversation.builder()
                    .user(user)
                    .title(request.getMessage() != null && request.getMessage().length() > 20 ? request.getMessage().substring(0, 20) + "..." : request.getMessage())
                    .isDeleted(false)
                    .build();
            conversation = conversationRepository.save(conversation);
        }

        // 3. Save User Message
        AiMessage userMsg = AiMessage.builder()
                .conversation(conversation)
                .senderRole(AiRole.USER)
                .content(request.getMessage())
                .build();
        messageRepository.save(userMsg);

        // 4. Determine Agent Name based on User Role
        String agentName = mapRoleToAgentName(user.getRole());

        // 5. Prepare Context (History) for RAG
        // We'll fetch last 10 messages for context window
        List<AiMessage> historyMessages = messageRepository.findByConversationIdOrderByCreatedAtAsc(conversation.getId());

        List<PythonChatRequest.HistoryItem> historyMessagesMapped = historyMessages.stream()
                // exclude current message which is the last one added
                .filter(m -> !m.getId().equals(userMsg.getId()))
                .map(m -> PythonChatRequest.HistoryItem.builder()
                        .role(m.getSenderRole() == AiRole.USER ? "human" : "ai")
                        .content(m.getContent())
                        .build())
                .collect(Collectors.toList());

        // 6. Call Python Service
        PythonChatRequest pythonRequest = PythonChatRequest.builder()
                .query(request.getMessage())
                .agent_name(agentName)
                .history(historyMessagesMapped)
                .mode(request.getMode()) // 传递模式参数到 Python 后端
                .build();

        String responseContent;
        try {
            PythonChatResponse pythonResponse = callPythonService(pythonRequest);
            responseContent = pythonResponse.getResponse();
        } catch (Exception e) {
            log.error("Failed to call AI service", e);
            responseContent = "Sorry, I am currently unavailable. Please try again later.";
        }

        // 7. Save AI Response
        AiMessage aiMsg = AiMessage.builder()
                .conversation(conversation)
                .senderRole(AiRole.ASSISTANT)
                .content(responseContent)
                .build();
        messageRepository.save(aiMsg);

        // 8. Return Response
        return ChatResponse.builder()
                .conversationId(conversation.getId())
                .response(responseContent)
                .agentName(agentName)
                .build();
    }

    private String mapRoleToAgentName(Role role) {
        if (role == null) return "nova";
        switch (role) {
            case DEVELOPER:
                return "neka";
            case RESEARCHER:
                return "bingchuanchuan";
            default:
                return "nova";
        }
    }

    private PythonChatResponse callPythonService(PythonChatRequest request) {
        String url = pythonServiceUrl + "/chat"; // Adjust endpoint as needed
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        if (request == null) {
            throw new IllegalArgumentException("Request payload cannot be null");
        }

        HttpEntity<PythonChatRequest> entity = new HttpEntity<>(request, headers);

        // This assumes the python service returns JSON structure matching PythonChatResponse
        ResponseEntity<PythonChatResponse> response = restTemplate.postForEntity(url, entity, PythonChatResponse.class);
        return response.getBody();
    }
}
