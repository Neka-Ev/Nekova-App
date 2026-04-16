package com.nekova.backend.dto;

import com.nekova.backend.entity.Role;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserResponse {
    private Long id;
    private String email;
    private String nickname;
    private String avatarUrl;
    private String githubProfileUrl;
    private Role role;
    private boolean githubRoleSelectionRequired;
    private String token; // Optional: JWT token if implemented
}

