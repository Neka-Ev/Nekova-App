package com.nekova.backend.repository;

import com.nekova.backend.entity.AnalyticsAggregationCheckpoint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AnalyticsAggregationCheckpointRepository extends JpaRepository<AnalyticsAggregationCheckpoint, String> {

    @Query(
            value = "SELECT job_name, last_aggregated_id, NOW() AS updated_at " +
                    "FROM analytics_agg_checkpoint WHERE job_name = :jobName FOR UPDATE",
            nativeQuery = true
    )
    Optional<AnalyticsAggregationCheckpoint> findByJobNameForUpdate(@Param("jobName") String jobName);
}

