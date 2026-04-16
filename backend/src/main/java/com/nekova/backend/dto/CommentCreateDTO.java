package com.nekova.backend.dto;

import lombok.Data;

@Data
public class CommentCreateDTO {
    private Long postId;
    private Long authorId; // 暂时前端写死，以后走登录Token
    private String content;
}