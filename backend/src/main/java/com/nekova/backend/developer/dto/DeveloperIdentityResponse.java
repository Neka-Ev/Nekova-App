package com.nekova.backend.developer.dto;

import com.nekova.backend.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeveloperIdentityResponse {
    private Long id;
    private String email;
    private String nickname;
    private Role role;
    private Boolean developer;
}

