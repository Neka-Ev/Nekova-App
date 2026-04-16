package com.nekova.backend.dto;

import lombok.Data;

@Data
public class FollowActionDTO {
    private Long followerId; // 关注者 (当前登录用户)
    private Long followingId; // 被关注者 (帖子作者)
}