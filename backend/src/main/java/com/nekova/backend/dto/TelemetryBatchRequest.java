package com.nekova.backend.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class TelemetryBatchRequest {
    private Long userId;
    private List<TelemetryEventRequest> events;

    @Data
    public static class TelemetryEventRequest {
        private String eventName;
        private String sessionId;
        private String pagePath;
        private Integer durationSeconds;
        private String eventTime;
        private Map<String, Object> props;
    }
}

