package com.nekova.backend.dto;

import lombok.Data;

@Data
public class GithubLoginRequest {
	private String code;
	private String role;
}

