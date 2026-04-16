package com.nekova.backend.service;

import com.nekova.backend.dto.StudyCenterOverviewResponse;
import com.nekova.backend.dto.StudyCenterLeaderboardResponse;
import com.nekova.backend.entity.UserBehaviorDailyStat;
import com.nekova.backend.entity.UserBehaviorEvent;
import com.nekova.backend.entity.User;
import com.nekova.backend.repository.UserFollowRepository;
import com.nekova.backend.repository.UserRepository;
import com.nekova.backend.repository.UserBehaviorDailyStatRepository;
import com.nekova.backend.repository.UserBehaviorEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Comparator;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StudyCenterService {

    private static final String PAGE_STAY = "page_stay";
    private static final String LOGIN_SUCCESS = "login_success";
    private static final String FORUM_POST_CREATE = "forum_post_create";
    private static final String FORUM_COMMENT_CREATE = "forum_comment_create";
    private static final String FORUM_POST_LIKE = "forum_post_like";

    private final UserBehaviorEventRepository userBehaviorEventRepository;
    private final UserBehaviorDailyStatRepository userBehaviorDailyStatRepository;
    private final UserRepository userRepository;
    private final UserFollowRepository userFollowRepository;

    public StudyCenterOverviewResponse getOverview(Long userId, String range, String anchorDate) {
        String safeRange = normalizeRange(range);
        TimeWindow window = buildWindow(safeRange, anchorDate);
        LocalDate today = LocalDate.now();
        LocalDateTime todayStart = today.atStartOfDay();

        List<StudyCenterOverviewResponse.UsagePoint> usageSeries = buildUsageSeries(userId, safeRange, window);

        long totalOnlineSecondsFromDaily = nvl(userBehaviorDailyStatRepository.sumOnlineSecondsByUserId(userId));
        long totalOnlineSecondsFromRaw = nvl(userBehaviorEventRepository.sumDurationSecondsByUserAndEventNameAndEventTimeBetween(
                userId,
                PAGE_STAY,
                todayStart,
                LocalDateTime.now()
        ));
        long totalOnlineSeconds = totalOnlineSecondsFromDaily + totalOnlineSecondsFromRaw;

        Set<LocalDate> activeLoginDates = new HashSet<>(userBehaviorDailyStatRepository.findLoginDatesByUserId(userId));
        activeLoginDates.addAll(userBehaviorEventRepository.findDistinctEventDates(userId, LOGIN_SUCCESS));
        int activeDays = activeLoginDates.size();
        int currentStreak = calculateCurrentStreak(activeLoginDates);

        CommunityTotals totals = buildCommunityTotals(userId, window);

        StudyCenterOverviewResponse.Profile profile = new StudyCenterOverviewResponse.Profile(
                activeDays,
                Math.toIntExact(totalOnlineSeconds / 60),
                currentStreak
        );

        StudyCenterOverviewResponse.CommunityStats communityStats = new StudyCenterOverviewResponse.CommunityStats(
                Math.toIntExact(totals.posts()),
                Math.toIntExact(totals.likes()),
                Math.toIntExact(totals.comments())
        );

        return new StudyCenterOverviewResponse(safeRange, profile, usageSeries, communityStats);
    }

    public StudyCenterLeaderboardResponse getLeaderboard(Long currentUserId, String range, String metric, String anchorDate) {
        String safeRange = normalizeRange(range);
        String safeMetric = normalizeMetric(metric);
        TimeWindow window = buildWindow(safeRange, anchorDate);

        List<StudyCenterLeaderboardResponse.RankItem> fullRanking = userRepository.findAll().stream()
                .map((user) -> toRankItem(user, currentUserId, window))
                .sorted(rankComparator(safeMetric))
                .collect(Collectors.toList());

        Integer myRank = null;
        if (currentUserId != null) {
            for (int i = 0; i < fullRanking.size(); i++) {
                if (currentUserId.equals(fullRanking.get(i).userId())) {
                    myRank = i + 1;
                    break;
                }
            }
        }

        List<StudyCenterLeaderboardResponse.RankItem> ranking = fullRanking.stream()
                .limit(5)
                .collect(Collectors.toList());

        return new StudyCenterLeaderboardResponse(safeRange, safeMetric, ranking, myRank);
    }

    private StudyCenterLeaderboardResponse.RankItem toRankItem(User user, Long currentUserId, TimeWindow window) {
        Long userId = user.getId();

        List<UserBehaviorDailyStat> dailyStats = userBehaviorDailyStatRepository.findByUserIdAndStatDateBetween(
                userId,
                window.startDate(),
                window.endDate()
        );

        int loginDaysDaily = (int) dailyStats.stream().filter((d) -> (d.getLoginCount() == null ? 0 : d.getLoginCount()) > 0).count();
        int onlineSecondsDaily = dailyStats.stream().mapToInt((d) -> d.getOnlineSeconds() == null ? 0 : d.getOnlineSeconds()).sum();
        int postsDaily = dailyStats.stream().mapToInt((d) -> d.getPostCount() == null ? 0 : d.getPostCount()).sum();
        int likesDaily = dailyStats.stream().mapToInt((d) -> d.getLikeCount() == null ? 0 : d.getLikeCount()).sum();
        int commentsDaily = dailyStats.stream().mapToInt((d) -> d.getCommentCount() == null ? 0 : d.getCommentCount()).sum();

        int onlineSecondsRaw = Math.toIntExact(nvl(userBehaviorEventRepository.sumDurationSecondsByUserAndEventNameAndEventTimeBetween(
                userId,
                PAGE_STAY,
                window.start(),
                window.end()
        )));
        int postsRaw = Math.toIntExact(userBehaviorEventRepository.countByUserIdAndEventNameAndEventTimeBetween(
                userId, FORUM_POST_CREATE, window.start(), window.end()
        ));
        int likesRaw = Math.toIntExact(userBehaviorEventRepository.countByUserIdAndEventNameAndEventTimeBetween(
                userId, FORUM_POST_LIKE, window.start(), window.end()
        ));
        int commentsRaw = Math.toIntExact(userBehaviorEventRepository.countByUserIdAndEventNameAndEventTimeBetween(
                userId, FORUM_COMMENT_CREATE, window.start(), window.end()
        ));

        Set<LocalDate> loginDates = new HashSet<>();
        for (UserBehaviorDailyStat stat : dailyStats) {
            if ((stat.getLoginCount() == null ? 0 : stat.getLoginCount()) > 0) {
                loginDates.add(stat.getStatDate());
            }
        }
        loginDates.addAll(userBehaviorEventRepository.findDistinctEventDatesByUserAndEventNameAndEventTimeBetween(
                userId,
                LOGIN_SUCCESS,
                window.start(),
                window.end()
        ));

        int loginDays = Math.max(loginDaysDaily, loginDates.size());
        int onlineMinutes = (onlineSecondsDaily + onlineSecondsRaw) / 60;
        int posts = postsDaily + postsRaw;
        int likes = likesDaily + likesRaw;
        int comments = commentsDaily + commentsRaw;
        int activityScore = comments * 2 + likes * 3 + posts * 5;

        boolean isFollowed = false;
        if (currentUserId != null && !currentUserId.equals(userId)) {
            isFollowed = userFollowRepository.findByFollowerIdAndFollowingId(currentUserId, userId).isPresent();
        }

        return new StudyCenterLeaderboardResponse.RankItem(
                userId,
                user.getNickname(),
                user.getRole().name(),
                user.getAvatarUrl(),
                loginDays,
                onlineMinutes,
                posts,
                likes,
                comments,
                activityScore,
                isFollowed
        );
    }

    private Comparator<StudyCenterLeaderboardResponse.RankItem> rankComparator(String metric) {
        Comparator<StudyCenterLeaderboardResponse.RankItem> tieBreaker = Comparator
                .comparing(StudyCenterLeaderboardResponse.RankItem::activityScore).reversed()
                .thenComparing(StudyCenterLeaderboardResponse.RankItem::onlineMinutes).reversed()
                .thenComparing(StudyCenterLeaderboardResponse.RankItem::loginDays).reversed();

        if ("loginDays".equals(metric)) {
            return Comparator.comparing(StudyCenterLeaderboardResponse.RankItem::loginDays).reversed().thenComparing(tieBreaker);
        }
        if ("onlineMinutes".equals(metric)) {
            return Comparator.comparing(StudyCenterLeaderboardResponse.RankItem::onlineMinutes).reversed().thenComparing(tieBreaker);
        }
        return Comparator.comparing(StudyCenterLeaderboardResponse.RankItem::activityScore).reversed().thenComparing(tieBreaker);
    }

    private String normalizeMetric(String metric) {
        if ("loginDays".equals(metric) || "onlineMinutes".equals(metric) || "activityScore".equals(metric)) {
            return metric;
        }
        return "activityScore";
    }

    private List<StudyCenterOverviewResponse.UsagePoint> buildUsageSeries(Long userId, String range, TimeWindow window) {
        if ("day".equals(range)) {
            List<UserBehaviorEvent> events = userBehaviorEventRepository.findByUserIdAndEventNameAndEventTimeBetween(
                    userId,
                    PAGE_STAY,
                    window.start(),
                    window.end()
            );
            int fallbackMinutes = userBehaviorDailyStatRepository.findByUserIdAndStatDateBetween(
                            userId,
                            window.startDate(),
                            window.endDate()
                    ).stream()
                    .mapToInt((stat) -> stat.getOnlineSeconds() == null ? 0 : stat.getOnlineSeconds())
                    .sum() / 60;
            return buildDaySeries(events, fallbackMinutes);
        }

        List<UserBehaviorDailyStat> dailyStats = userBehaviorDailyStatRepository.findByUserIdAndStatDateBetween(
                userId,
                window.startDate(),
                window.endDate()
        );
        List<UserBehaviorEvent> rawEvents = userBehaviorEventRepository.findByUserIdAndEventNameAndEventTimeBetween(
                userId,
                PAGE_STAY,
                window.start(),
                window.end()
        );

        if ("month".equals(range)) {
            return buildMonthSeries(dailyStats, rawEvents, window.baseDate());
        }
        return buildWeekSeries(dailyStats, rawEvents, window.baseDate());
    }

    private CommunityTotals buildCommunityTotals(Long userId, TimeWindow window) {
        long dailyPosts = 0;
        long dailyLikes = 0;
        long dailyComments = 0;

        List<UserBehaviorDailyStat> dailyStats = userBehaviorDailyStatRepository.findByUserIdAndStatDateBetween(
                userId,
                window.startDate(),
                window.endDate()
        );
        for (UserBehaviorDailyStat stat : dailyStats) {
            dailyPosts += stat.getPostCount() == null ? 0 : stat.getPostCount();
            dailyLikes += stat.getLikeCount() == null ? 0 : stat.getLikeCount();
            dailyComments += stat.getCommentCount() == null ? 0 : stat.getCommentCount();
        }

        long rawPosts = userBehaviorEventRepository.countByUserIdAndEventNameAndEventTimeBetween(
                userId, FORUM_POST_CREATE, window.start(), window.end()
        );
        long rawLikes = userBehaviorEventRepository.countByUserIdAndEventNameAndEventTimeBetween(
                userId, FORUM_POST_LIKE, window.start(), window.end()
        );
        long rawComments = userBehaviorEventRepository.countByUserIdAndEventNameAndEventTimeBetween(
                userId, FORUM_COMMENT_CREATE, window.start(), window.end()
        );

        return new CommunityTotals(dailyPosts + rawPosts, dailyLikes + rawLikes, dailyComments + rawComments);
    }

    private List<StudyCenterOverviewResponse.UsagePoint> buildDaySeries(List<UserBehaviorEvent> events, int fallbackDailyMinutes) {
        Map<Integer, Integer> secondsByBucket = new HashMap<>();
        for (int hour = 0; hour <= 21; hour += 3) {
            secondsByBucket.put(hour, 0);
        }

        for (UserBehaviorEvent event : events) {
            int hour = event.getEventTime().getHour();
            int bucket = (hour / 3) * 3;
            secondsByBucket.computeIfPresent(bucket, (k, v) -> v + safeDuration(event));
        }

        if (events.isEmpty() && fallbackDailyMinutes > 0) {
            // Raw events may already be compacted into daily stats for historical days.
            secondsByBucket.put(12, fallbackDailyMinutes * 60);
        }

        List<StudyCenterOverviewResponse.UsagePoint> result = new ArrayList<>();
        for (int hour = 0; hour <= 21; hour += 3) {
            result.add(new StudyCenterOverviewResponse.UsagePoint(String.format("%02d:00", hour), secondsByBucket.get(hour) / 60));
        }
        return result;
    }

    private List<StudyCenterOverviewResponse.UsagePoint> buildWeekSeries(
            List<UserBehaviorDailyStat> stats,
            List<UserBehaviorEvent> rawEvents,
            LocalDate baseDate
    ) {
        Map<DayOfWeek, Integer> secondsByDay = new EnumMap<>(DayOfWeek.class);
        for (DayOfWeek day : DayOfWeek.values()) {
            secondsByDay.put(day, 0);
        }

        for (UserBehaviorDailyStat stat : stats) {
            DayOfWeek day = stat.getStatDate().getDayOfWeek();
            int value = stat.getOnlineSeconds() == null ? 0 : stat.getOnlineSeconds();
            secondsByDay.put(day, secondsByDay.get(day) + value);
        }

        for (UserBehaviorEvent event : rawEvents) {
            DayOfWeek day = event.getEventTime().getDayOfWeek();
            secondsByDay.put(day, secondsByDay.get(day) + safeDuration(event));
        }

        List<StudyCenterOverviewResponse.UsagePoint> result = new ArrayList<>();
        LocalDate weekStart = baseDate.with(DayOfWeek.MONDAY);
        for (int i = 0; i < 7; i++) {
            DayOfWeek day = weekStart.plusDays(i).getDayOfWeek();
            String label = day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
            result.add(new StudyCenterOverviewResponse.UsagePoint(label, secondsByDay.get(day) / 60));
        }
        return result;
    }

    private List<StudyCenterOverviewResponse.UsagePoint> buildMonthSeries(
            List<UserBehaviorDailyStat> stats,
            List<UserBehaviorEvent> rawEvents,
            LocalDate baseDate
    ) {
        int daysInMonth = baseDate.lengthOfMonth();
        Map<Integer, Integer> secondsByDay = new HashMap<>();
        for (int day = 1; day <= daysInMonth; day++) {
            secondsByDay.put(day, 0);
        }

        for (UserBehaviorDailyStat stat : stats) {
            int day = stat.getStatDate().getDayOfMonth();
            if (secondsByDay.containsKey(day)) {
                int value = stat.getOnlineSeconds() == null ? 0 : stat.getOnlineSeconds();
                secondsByDay.put(day, secondsByDay.get(day) + value);
            }
        }

        for (UserBehaviorEvent event : rawEvents) {
            int day = event.getEventTime().getDayOfMonth();
            if (secondsByDay.containsKey(day)) {
                secondsByDay.put(day, secondsByDay.get(day) + safeDuration(event));
            }
        }

        List<StudyCenterOverviewResponse.UsagePoint> result = new ArrayList<>();
        for (int day = 1; day <= daysInMonth; day++) {
            result.add(new StudyCenterOverviewResponse.UsagePoint(String.valueOf(day), secondsByDay.get(day) / 60));
        }
        return result;
    }

    private int calculateCurrentStreak(Set<LocalDate> activeLoginDates) {
        if (activeLoginDates.isEmpty()) {
            return 0;
        }

        LocalDate cursor = LocalDate.now();
        int streak = 0;
        while (activeLoginDates.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    private int safeDuration(UserBehaviorEvent event) {
        return event.getDurationSeconds() == null ? 0 : Math.max(0, event.getDurationSeconds());
    }

    private long nvl(Long value) {
        return value == null ? 0L : value;
    }

    private String normalizeRange(String range) {
        if ("day".equals(range) || "week".equals(range) || "month".equals(range)) {
            return range;
        }
        return "week";
    }

    private TimeWindow buildWindow(String range, String anchorDate) {
        LocalDate today = parseAnchorDate(anchorDate);
        if ("day".equals(range)) {
            return new TimeWindow(today.atStartOfDay(), today.atTime(LocalTime.MAX), today, today, today);
        }
        if ("month".equals(range)) {
            LocalDate monthStart = today.withDayOfMonth(1);
            LocalDate monthEnd = monthStart.plusMonths(1).minusDays(1);
            return new TimeWindow(monthStart.atStartOfDay(), monthEnd.atTime(LocalTime.MAX), today, monthStart, monthEnd);
        }

        LocalDate weekStart = today.with(DayOfWeek.MONDAY);
        LocalDate weekEnd = weekStart.plusDays(6);
        return new TimeWindow(weekStart.atStartOfDay(), weekEnd.atTime(LocalTime.MAX), today, weekStart, weekEnd);
    }

    private LocalDate parseAnchorDate(String anchorDate) {
        if (anchorDate == null || anchorDate.isBlank()) {
            return LocalDate.now();
        }
        try {
            return LocalDate.parse(anchorDate);
        } catch (DateTimeParseException ex) {
            return LocalDate.now();
        }
    }

    private record TimeWindow(
            LocalDateTime start,
            LocalDateTime end,
            LocalDate baseDate,
            LocalDate startDate,
            LocalDate endDate
    ) {}

    private record CommunityTotals(long posts, long likes, long comments) {}
}

