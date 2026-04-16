package com.nekova.backend.service;

import com.nekova.backend.entity.AnalyticsAggregationCheckpoint;
import com.nekova.backend.repository.AnalyticsAggregationCheckpointRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class StudyCenterAggregationService {

    private static final String JOB_NAME = "daily_stats_job";

    private final JdbcTemplate jdbcTemplate;
    private final AnalyticsAggregationCheckpointRepository checkpointRepository;

    @Value("${study-center.aggregation.batch-size:5000}")
    private int batchSize;

    @Transactional
    public AggregationResult aggregateOnce() {
        ensureCheckpointExists();
        normalizeCheckpointTimestamp();
        AnalyticsAggregationCheckpoint checkpoint = checkpointRepository.findByJobNameForUpdate(JOB_NAME)
                .orElseThrow(() -> new IllegalStateException("Checkpoint row is missing"));

        long startId = checkpoint.getLastAggregatedId() == null ? 0L : checkpoint.getLastAggregatedId();
        Long maxReadyId = jdbcTemplate.queryForObject(
                "SELECT MAX(id) FROM user_behavior_events WHERE event_date < CURDATE()",
                Long.class
        );

        if (maxReadyId == null || maxReadyId <= startId) {
            return new AggregationResult(0L, 0L, 0, 0, false);
        }

        long endId = Math.min(startId + Math.max(1, batchSize), maxReadyId);

        int upserted = jdbcTemplate.update(
                "INSERT INTO user_behavior_daily_stats " +
                        "(user_id, stat_date, online_seconds, login_count, post_count, comment_count, like_count, created_at, updated_at) " +
                        "SELECT user_id, event_date, " +
                        "SUM(CASE WHEN event_name = 'page_stay' THEN duration_seconds ELSE 0 END) AS online_seconds, " +
                        "SUM(CASE WHEN event_name = 'login_success' THEN 1 ELSE 0 END) AS login_count, " +
                        "SUM(CASE WHEN event_name = 'forum_post_create' THEN 1 ELSE 0 END) AS post_count, " +
                        "SUM(CASE WHEN event_name = 'forum_comment_create' THEN 1 ELSE 0 END) AS comment_count, " +
                        "SUM(CASE WHEN event_name = 'forum_post_like' THEN 1 ELSE 0 END) AS like_count, " +
                        "NOW() AS created_at, NOW() AS updated_at " +
                        "FROM user_behavior_events " +
                        "WHERE id > ? AND id <= ? AND event_date < CURDATE() " +
                        "GROUP BY user_id, event_date " +
                        "ON DUPLICATE KEY UPDATE " +
                        "online_seconds = online_seconds + VALUES(online_seconds), " +
                        "login_count = login_count + VALUES(login_count), " +
                        "post_count = post_count + VALUES(post_count), " +
                        "comment_count = comment_count + VALUES(comment_count), " +
                        "like_count = like_count + VALUES(like_count), " +
                        "updated_at = NOW()",
                startId,
                endId
        );

        checkpoint.setLastAggregatedId(endId);
        checkpointRepository.save(checkpoint);

        int deleted = jdbcTemplate.update(
                "DELETE FROM user_behavior_events WHERE id > ? AND id <= ? AND event_date < CURDATE()",
                startId,
                endId
        );

        boolean hasMore = endId < maxReadyId;
        return new AggregationResult(startId, endId, upserted, deleted, hasMore);
    }

    private void ensureCheckpointExists() {
        if (checkpointRepository.existsById(JOB_NAME)) {
            return;
        }
        checkpointRepository.save(AnalyticsAggregationCheckpoint.builder()
                .jobName(JOB_NAME)
                .lastAggregatedId(0L)
                .build());
    }

    private void normalizeCheckpointTimestamp() {
        // Legacy rows may contain zero datetime, which MariaDB JDBC cannot deserialize.
        jdbcTemplate.update(
                "UPDATE analytics_agg_checkpoint SET updated_at = NOW() " +
                        "WHERE job_name = ? AND (updated_at IS NULL OR updated_at < '1000-01-01 00:00:00')",
                JOB_NAME
        );
    }

    public record AggregationResult(
            long startId,
            long endId,
            int upsertedRows,
            int deletedRows,
            boolean hasMore
    ) {}
}

