package com.nekova.backend.repository;

import com.nekova.backend.entity.UserBehaviorDailyStat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface UserBehaviorDailyStatRepository extends JpaRepository<UserBehaviorDailyStat, Long> {

    List<UserBehaviorDailyStat> findByUserIdAndStatDateBetween(Long userId, LocalDate startDate, LocalDate endDate);

    @Query("select coalesce(sum(d.onlineSeconds), 0) from UserBehaviorDailyStat d where d.userId = :userId")
    Long sumOnlineSecondsByUserId(@Param("userId") Long userId);

    @Query("select d.statDate from UserBehaviorDailyStat d where d.userId = :userId and d.loginCount > 0")
    List<LocalDate> findLoginDatesByUserId(@Param("userId") Long userId);
}

