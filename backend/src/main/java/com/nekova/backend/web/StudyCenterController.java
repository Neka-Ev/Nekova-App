package com.nekova.backend.web;

import com.nekova.backend.dto.StudyCenterOverviewResponse;
import com.nekova.backend.dto.StudyCenterLeaderboardResponse;
import com.nekova.backend.dto.TelemetryBatchRequest;
import com.nekova.backend.service.StudyCenterService;
import com.nekova.backend.service.UserTelemetryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class StudyCenterController {

    private final UserTelemetryService userTelemetryService;
    private final StudyCenterService studyCenterService;

    @PostMapping("/analytics/events/batch")
    public ResponseEntity<Map<String, Object>> ingestEvents(@RequestBody TelemetryBatchRequest request) {
        int stored = userTelemetryService.ingestBatch(request);
        return ResponseEntity.ok(Map.of("stored", stored));
    }

    @GetMapping("/study-center/overview")
    public ResponseEntity<StudyCenterOverviewResponse> getOverview(
            @RequestParam Long userId,
            @RequestParam(defaultValue = "week") String range,
            @RequestParam(required = false) String anchorDate
    ) {
        return ResponseEntity.ok(studyCenterService.getOverview(userId, range, anchorDate));
    }

    @GetMapping("/study-center/leaderboard")
    public ResponseEntity<StudyCenterLeaderboardResponse> getLeaderboard(
            @RequestParam Long userId,
            @RequestParam(defaultValue = "week") String range,
            @RequestParam(defaultValue = "activityScore") String metric,
            @RequestParam(required = false) String anchorDate
    ) {
        return ResponseEntity.ok(studyCenterService.getLeaderboard(userId, range, metric, anchorDate));
    }
}

