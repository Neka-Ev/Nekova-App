package com.nekova.backend.dto;

import lombok.Data;

@Data
public class UserProfileUpdateRequest {
    private String nickname;
    private String avatarUrl;
    private String coverUrl;
    private String bio;
    private String location;
    private String industry;
    private String education;
}

