package com.nekova.backend.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class PostDetailVO {
    private Long id;
    private String title;
    private String content;
    private Long authorId;
    private String authorName;
    private String avatarUrl;
    private String authorIpLocation;
    private String authorRole;
    private Integer likeCount;
    private Integer commentCount;
    private List<String> imageUrls;
    private LocalDateTime createdAt;

    private Boolean isLiked;
    private Boolean isCollected;
    private Boolean isFollowed;
}