package com.nekova.backend.developer.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectConfigResponse {
    private String id;
    private String skill;
    private String projectName;
    private String demoType;
    private String sessionStatus;
    private String skillProgressStatus;
    private Integer currentStepNo;
    private String sessionStateJson;
    private Boolean placeholder;
    private String message;
    private List<Object> steps;
}

