package com.nekova.backend.developer.web;

import com.nekova.backend.developer.dto.*;
import com.nekova.backend.developer.service.DeveloperDashboardService;
import com.nekova.backend.developer.service.DeveloperDbInitializeService;
import com.nekova.backend.developer.service.DeveloperIdentityService;
import com.nekova.backend.developer.service.DeveloperProjectProgressService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class DeveloperController {

    private final DeveloperIdentityService identityService;
    private final DeveloperDashboardService dashboardService;
    private final DeveloperProjectProgressService projectProgressService;
    private final DeveloperDbInitializeService developerDbInitializeService;

    @GetMapping("/api/developer/identity")
    public ResponseEntity<DeveloperIdentityResponse> getIdentity(@RequestParam Long userId) {
        return ResponseEntity.ok(identityService.getIdentity(userId));
    }

    @GetMapping("/api/developer/dashboard")
    public ResponseEntity<DashboardResponse> getDashboard(@RequestParam Long userId) {
        return ResponseEntity.ok(dashboardService.getDashboard(userId));
    }

    @GetMapping({"/api/developer/projects/{skillId}/config", "/api/projects/{skillId}"})
    public ResponseEntity<ProjectConfigResponse> getProjectConfig(
            @PathVariable String skillId,
            @RequestParam Long userId
    ) {
        return ResponseEntity.ok(projectProgressService.loadProjectConfig(userId, skillId));
    }

    @PostMapping({"/api/developer/projects/step-completion", "/api/projects/step-completion"})
    public ResponseEntity<ApiAckResponse> submitStepCompletion(@RequestBody @Valid StepCompletionRequest request) {
        return ResponseEntity.ok(projectProgressService.submitStepCompletion(request));
    }

    @PostMapping({"/api/developer/projects/step-reward", "/api/projects/step-reward"})
    public ResponseEntity<ApiAckResponse> submitStepReward(@RequestBody @Valid StepRewardRequest request) {
        return ResponseEntity.ok(projectProgressService.submitStepReward(request));
    }

    @PostMapping({"/api/developer/projects/session-complete", "/api/projects/session-complete"})
    public ResponseEntity<ApiAckResponse> completeProjectSession(@RequestBody @Valid ProjectSessionCompleteRequest request) {
        return ResponseEntity.ok(projectProgressService.completeProjectSession(request));
    }

    @PostMapping("/api/developer/developer_db_initialize")
    public ResponseEntity<ApiAckResponse> developerDbInitialize(@RequestParam Long userId) {
        developerDbInitializeService.developer_db_initialize(userId);
        return ResponseEntity.ok(ApiAckResponse.builder()
                .ok(true)
                .message("developer_db_initialize completed")
                .data(Map.of("userId", userId))
                .build());
    }
}
