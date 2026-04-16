package com.nekova.backend.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MessageVO {
    private Long senderId;
    private String content;
    private String time;
}