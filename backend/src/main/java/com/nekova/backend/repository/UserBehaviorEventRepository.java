package com.nekova.backend.repository;

import com.nekova.backend.entity.UserBehaviorEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface UserBehaviorEventRepository extends JpaRepository<UserBehaviorEvent, Long> {

    List<UserBehaviorEvent> findByUserIdAndEventNameAndEventTimeBetween(
            Long userId,
            String eventName,
            LocalDateTime start,
            LocalDateTime end
    );

    @Query("select coalesce(sum(e.durationSeconds), 0) from UserBehaviorEvent e where e.userId = :userId and e.eventName = :eventName")
    Long sumDurationSecondsByUserAndEventName(@Param("userId") Long userId, @Param("eventName") String eventName);

    @Query("select coalesce(sum(e.durationSeconds), 0) from UserBehaviorEvent e where e.userId = :userId and e.eventName = :eventName and e.eventTime between :start and :end")
    Long sumDurationSecondsByUserAndEventNameAndEventTimeBetween(
            @Param("userId") Long userId,
            @Param("eventName") String eventName,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );

    @Query("select count(distinct e.eventDate) from UserBehaviorEvent e where e.userId = :userId and e.eventName = :eventName")
    Long countDistinctEventDays(@Param("userId") Long userId, @Param("eventName") String eventName);

    @Query("select distinct e.eventDate from UserBehaviorEvent e where e.userId = :userId and e.eventName = :eventName")
    List<LocalDate> findDistinctEventDates(@Param("userId") Long userId, @Param("eventName") String eventName);

    @Query("select distinct e.eventDate from UserBehaviorEvent e where e.userId = :userId and e.eventName = :eventName and e.eventTime between :start and :end")
    List<LocalDate> findDistinctEventDatesByUserAndEventNameAndEventTimeBetween(
            @Param("userId") Long userId,
            @Param("eventName") String eventName,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );

    long countByUserIdAndEventNameAndEventTimeBetween(
            Long userId,
            String eventName,
            LocalDateTime start,
            LocalDateTime end
    );
}

