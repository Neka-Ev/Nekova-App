package com.nekova.backend.developer.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ProjectSessionCompleteRequest {

	private Long userId;

	@NotBlank
	private String skillId;

	// 1-based step pointer after completion, usually totalSteps + 1.
	private Integer nextStepNo;

	// Optional runtime snapshot for restoring completion summary state.
	private String sessionStateJson;
}

