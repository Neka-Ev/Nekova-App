package com.nekova.backend.dto;

import java.util.List;

public record StudyCenterLeaderboardResponse(
        String range,
        String metric,
        List<RankItem> rankings,
        Integer myRank
) {
    public record RankItem(
            Long userId,
            String nickname,
            String role,
            String avatarUrl,
            Integer loginDays,
            Integer onlineMinutes,
            Integer posts,
            Integer likes,
            Integer comments,
            Integer activityScore,
            Boolean isFollowedByCurrentUser
    ) {}
}

