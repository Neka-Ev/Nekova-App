package com.nekova.backend.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class PostVO {
    private Long id;
    private String title;
    private String snippet; // 帖子摘要（内容前几十字）
    private Long authorId;
    private String authorName;
    private String avatarUrl;
    private String authorRole;
    private Integer viewCount;
    private Integer likeCount;
    private Integer commentCount;
    private List<String> imageUrls;
    private LocalDateTime createdAt;
}