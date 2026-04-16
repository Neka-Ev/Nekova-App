package com.nekova.backend.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserProfileVO {
    private Long id;
    private String nickname;
    private String email;
    private String avatarUrl;
    private String coverUrl;
    private String bio;
    private String location;
    private String industry;
    private String education;
    private String ipAddress;
    private String ipLocation;
    private Long followingCount; // 关注了多少人
    private Long followerCount; // 粉丝数
}