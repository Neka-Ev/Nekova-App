package com.nekova.backend.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserCardVO {
    private Long userId;
    private String nickname;
    private String role;
    private String avatarUrl;
    private Boolean isMutual; // 是否互相关注 (重点！)
}