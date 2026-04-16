package com.nekova.backend.dto;

import lombok.Data;

import java.util.List;

@Data
public class PostCreateDTO {
    private String title;
    private String content;
    private Long authorId; // 暂时由前端传过来，后续有了登录系统后从 Token 里取
    private List<String> imageUrls;
}