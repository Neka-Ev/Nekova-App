package com.nekova.backend.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nekova.backend.dto.TelemetryBatchRequest;
import com.nekova.backend.entity.UserBehaviorEvent;
import com.nekova.backend.repository.UserBehaviorEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserTelemetryService {

    private final UserBehaviorEventRepository userBehaviorEventRepository;
    private final ObjectMapper objectMapper;
    private static final ZoneId STORAGE_ZONE = ZoneId.systemDefault();

    @Transactional
    public int ingestBatch(TelemetryBatchRequest request) {
        if (request == null || request.getUserId() == null || request.getEvents() == null || request.getEvents().isEmpty()) {
            return 0;
        }

        List<UserBehaviorEvent> events = new ArrayList<>();
        for (TelemetryBatchRequest.TelemetryEventRequest item : request.getEvents()) {
            if (item == null || item.getEventName() == null || item.getEventName().isBlank()) {
                continue;
            }

            LocalDateTime eventTime = parseEventTime(item.getEventTime());
            events.add(UserBehaviorEvent.builder()
                    .userId(request.getUserId())
                    .sessionId(item.getSessionId())
                    .eventName(item.getEventName().trim())
                    .pagePath(item.getPagePath())
                    .durationSeconds(Math.max(0, item.getDurationSeconds() == null ? 0 : item.getDurationSeconds()))
                    .eventTime(eventTime)
                    .eventDate(eventTime.toLocalDate())
                    .propsJson(writeProps(item.getProps()))
                    .build());
        }

        if (events.isEmpty()) {
            return 0;
        }

        userBehaviorEventRepository.saveAll(events);
        return events.size();
    }

    private LocalDateTime parseEventTime(String raw) {
        if (raw == null || raw.isBlank()) {
            return LocalDateTime.now();
        }

        try {
            return OffsetDateTime.parse(raw)
                    .atZoneSameInstant(STORAGE_ZONE)
                    .toLocalDateTime();
        } catch (DateTimeParseException ignored) {
            return LocalDateTime.now();
        }
    }

    private String writeProps(Map<String, Object> props) {
        if (props == null || props.isEmpty()) {
            return "{}";
        }

        try {
            return objectMapper.writeValueAsString(props);
        } catch (JsonProcessingException ignored) {
            return "{}";
        }
    }
}

