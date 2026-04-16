package com.nekova.backend.dto;

import com.nekova.backend.entity.User;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class GitHubLoginResult {
    private User user;
    private boolean firstLogin;
}
