package com.nekova.backend.developer.repository;

import com.nekova.backend.developer.entity.XpLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface XpLogRepository extends JpaRepository<XpLog, Long> {
	@Query("select coalesce(sum(x.changeAmount), 0) from XpLog x where x.userId = :userId and x.sourceType = :sourceType and x.createdAt >= :start and x.createdAt < :end")
	Integer sumChangeAmountByUserIdAndSourceTypeAndCreatedAtBetween(
			@Param("userId") Long userId,
			@Param("sourceType") String sourceType,
			@Param("start") LocalDateTime start,
			@Param("end") LocalDateTime end
	);
}

