package com.nekova.backend.dto;

import java.util.List;

public record StudyCenterOverviewResponse(
        String range,
        Profile profile,
        List<UsagePoint> usageSeries,
        CommunityStats communityStats
) {
    public record Profile(
            Integer activeDays,
            Integer totalOnlineMinutes,
            Integer currentStreakDays
    ) {}

    public record UsagePoint(
            String label,
            Integer minutes
    ) {}

    public record CommunityStats(
            Integer posts,
            Integer likes,
            Integer comments
    ) {}
}

