package com.nekova.backend.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class CommentVO {
    private Long id;
    private Long authorId;
    private String authorName;
    private String avatarUrl;
    private String authorIpLocation;
    private String content;
    private LocalDateTime createdAt;
}